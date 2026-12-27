package com.roiguri.burstalarm.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.roiguri.burstalarm.NotificationPriorityHelper
import com.roiguri.burstalarm.NotificationPriorityHelper.requestLiveUpdatePromotion
import com.roiguri.burstalarm.data.TimerRepository
import com.roiguri.burstalarm.data.local.BurstDatabase
import com.roiguri.burstalarm.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class TimerRingingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var activeTimerId: Long = -1L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: return START_NOT_STICKY
        val timerId = intent.getLongExtra(TimerIntentExtras.EXTRA_TIMER_ID, activeTimerId)

        when (action) {
            ACTION_START_RINGING -> {
                activeTimerId = timerId
                activeRingingTimerId = timerId
                val label = intent.getStringExtra(TimerIntentExtras.EXTRA_TIMER_LABEL).orEmpty()
                ensureNotificationChannel()
                val notification = buildNotification(timerId, label)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }

                acquireWakeLock()
                ActiveTimerNotifier.cancel(applicationContext, timerId)
                launchRingingActivity(timerId, label)

                serviceScope.launch {
                    val repo = TimerRepository(BurstDatabase.getInstance(applicationContext).timerDao())
                    repo.markRinging(timerId)
                    val latestLabel = repo.getTimerById(timerId)?.label?.ifBlank { label } ?: label

                    val prefs = runCatching {
                        UserPreferencesRepository(applicationContext).preferencesFlow.first()
                    }.getOrNull()
                    val preferredUri = prefs?.alarmSoundUri
                        ?.takeIf { it.isNotBlank() }
                        ?.let { runCatching { Uri.parse(it) }.getOrNull() }
                    startAudioAndVibration(preferredUri)

                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(NOTIFICATION_ID, buildNotification(timerId, latestLabel))
                }
            }

            ACTION_DISMISS_TIMER -> {
                activeRingingTimerId = null
                stopAudioAndVibration()
                broadcastCloseUi()
                serviceScope.launch {
                    if (timerId > 0L) {
                        val repo = TimerRepository(BurstDatabase.getInstance(applicationContext).timerDao())
                        TimerScheduler(applicationContext).cancelTimer(timerId)
                        repo.deleteTimer(timerId)
                        ActiveTimerNotifier.sync(applicationContext, repo.getAllTimersOnce())
                    }
                    stopSelfSafely()
                }
            }

            ACTION_ADD_ONE_MINUTE -> {
                activeRingingTimerId = null
                stopAudioAndVibration()
                broadcastCloseUi()
                serviceScope.launch {
                    if (timerId > 0L) {
                        val repo = TimerRepository(BurstDatabase.getInstance(applicationContext).timerDao())
                        val timer = repo.getTimerById(timerId)
                        if (timer != null) {
                            val extended = repo.addOneMinute(timer)
                            TimerScheduler(applicationContext).scheduleTimer(extended)
                        }
                        ActiveTimerNotifier.sync(applicationContext, repo.getAllTimersOnce())
                    }
                    stopSelfSafely()
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        activeRingingTimerId = null
        broadcastCloseUi()
        stopAudioAndVibration()
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun broadcastCloseUi() {
        sendBroadcast(Intent(ACTION_CLOSE_RINGING_UI).setPackage(packageName))
    }

    private fun stopSelfSafely() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        releaseWakeLock()
        stopSelf()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Finished Timers",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when a running timer finishes"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(timerId: Long, label: String): Notification {
        val fullScreenIntent = Intent(this, TimerRingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(TimerIntentExtras.EXTRA_TIMER_ID, timerId)
            putExtra(TimerIntentExtras.EXTRA_TIMER_LABEL, label)
        }
        val fullScreenPi = PendingIntent.getActivity(
            this,
            5101,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(this, TimerRingingService::class.java).apply {
            action = ACTION_DISMISS_TIMER
            putExtra(TimerIntentExtras.EXTRA_TIMER_ID, timerId)
        }
        val dismissPi = PendingIntent.getService(
            this,
            5102,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val addOneIntent = Intent(this, TimerRingingService::class.java).apply {
            action = ACTION_ADD_ONE_MINUTE
            putExtra(TimerIntentExtras.EXTRA_TIMER_ID, timerId)
        }
        val addOnePi = PendingIntent.getService(
            this,
            5103,
            addOneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (label.isNotBlank()) "$label · Time's up" else "Timer finished"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setColor(NotificationPriorityHelper.accentColor(this))
            .setContentTitle(title)
            .setContentText("Tap to open or dismiss")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setSortKey(NotificationPriorityHelper.SORT_RINGING_TIMER)
            .setFullScreenIntent(fullScreenPi, true)
            .setContentIntent(fullScreenPi)
            .requestLiveUpdatePromotion(shortCriticalText = "00:00")
            .addAction(0, "+1:00", addOnePi)
            .addAction(0, "Dismiss", dismissPi)
            .build()
    }

    private fun launchRingingActivity(timerId: Long, label: String) {
        val intent = Intent(this, TimerRingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(TimerIntentExtras.EXTRA_TIMER_ID, timerId)
            putExtra(TimerIntentExtras.EXTRA_TIMER_LABEL, label)
        }
        runCatching { startActivity(intent) }
    }

    private fun startAudioAndVibration(preferredUri: Uri?) {
        stopAudioAndVibration()
        val uri = preferredUri
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        if (uri != null) {
            runCatching {
                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(applicationContext, uri)
                    isLooping = true
                    prepare()
                    start()
                }
            }
        }

        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            val pattern = longArrayOf(0, 450, 350, 450, 650)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, 0)
            }
        }
    }

    private fun stopAudioAndVibration() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator.cancel()
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "BurstAlarm:TimerRingingWakeLock"
        ).apply {
            acquire(10 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    companion object {
        const val CHANNEL_ID = "burst_timer_ringing"
        const val NOTIFICATION_ID = 4202
        const val ACTION_START_RINGING = "com.roiguri.burstalarm.timer.START_RINGING"
        const val ACTION_DISMISS_TIMER = "com.roiguri.burstalarm.timer.DISMISS"
        const val ACTION_ADD_ONE_MINUTE = "com.roiguri.burstalarm.timer.ADD_ONE_MINUTE"
        const val ACTION_CLOSE_RINGING_UI = "com.roiguri.burstalarm.timer.CLOSE_RINGING_UI"

        @Volatile
        var activeRingingTimerId: Long? = null
    }
}
