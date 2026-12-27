package com.roiguri.burstalarm.alarm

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
import com.roiguri.burstalarm.data.local.BurstDatabase
import com.roiguri.burstalarm.data.preferences.UserPreferencesRepository
import com.roiguri.burstalarm.model.AlarmStatus
import com.roiguri.burstalarm.ui.alarms.PolarDialMath
import com.roiguri.burstalarm.ui.theme.resolveIs24Hour
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AlarmRingingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var activeClusterId: Long = -1L
    private var activeInstanceId: Long = -1L
    private var activeInstanceIndex: Int = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: return START_NOT_STICKY

        when (action) {
            ACTION_START_RINGING -> {
                activeClusterId = intent.getLongExtra(AlarmIntentExtras.EXTRA_CLUSTER_ID, -1L)
                activeInstanceId = intent.getLongExtra(AlarmIntentExtras.EXTRA_INSTANCE_ID, -1L)
                activeInstanceIndex = intent.getIntExtra(AlarmIntentExtras.EXTRA_INSTANCE_INDEX, 0)
                activeRingingClusterId = activeClusterId
                val isSnooze = intent.getBooleanExtra(AlarmIntentExtras.EXTRA_IS_SNOOZE, false)

                ensureNotificationChannel()
                val notification = buildRingingNotification(
                    clusterId = activeClusterId,
                    instanceId = activeInstanceId,
                    instanceIndex = activeInstanceIndex,
                    isSnooze = isSnooze,
                    allowSnooze = false,
                    subtitle = if (isSnooze) "Snoozed alarm ringing" else "Alarm ringing"
                )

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
                UpcomingAlarmNotifier.cancel(applicationContext, activeClusterId)
                launchRingingActivity(activeClusterId, activeInstanceId, activeInstanceIndex, isSnooze)

                // Load user preferences (custom alarm sound + time format) and refine notification
                serviceScope.launch {
                    val prefs = runCatching {
                        UserPreferencesRepository(applicationContext).preferencesFlow.first()
                    }.getOrNull()
                    val preferredUri = prefs?.alarmSoundUri
                        ?.takeIf { it.isNotBlank() }
                        ?.let { runCatching { Uri.parse(it) }.getOrNull() }
                    startAlarmAudioAndVibration(preferredUri)

                    val is24Hour = prefs?.timeFormatMode?.let {
                        resolveIs24Hour(it, applicationContext)
                    } ?: true

                    val cluster = BurstDatabase.getInstance(applicationContext)
                        .alarmDao()
                        .getClusterById(activeClusterId)
                        ?.toDomain()
                    if (cluster != null) {
                        val instMin = cluster.instances.getOrNull(activeInstanceIndex)?.minuteOfDay
                            ?: cluster.firstMinute
                        val timeText = PolarDialMath.formatTime(instMin, is24Hour)
                        val remainingEnabled = cluster.instances
                            .drop(activeInstanceIndex + 1)
                            .count { it.isEnabled }
                        val allowSnooze = remainingEnabled == 0
                        val detail = if (cluster.isBurst) {
                            if (allowSnooze) {
                                "$timeText · FINAL alarm (#${activeInstanceIndex + 1} of ${cluster.instances.size})"
                            } else {
                                "$timeText · Burst #${activeInstanceIndex + 1} of ${cluster.instances.size}"
                            }
                        } else {
                            "$timeText · Alarm"
                        }
                        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        nm.notify(
                            NOTIFICATION_ID,
                            buildRingingNotification(
                                activeClusterId,
                                activeInstanceId,
                                activeInstanceIndex,
                                isSnooze,
                                allowSnooze,
                                detail,
                                shortChipText = timeText
                            )
                        )
                    }
                }
            }

            ACTION_DISMISS -> {
                val cid = intent.getLongExtra(AlarmIntentExtras.EXTRA_CLUSTER_ID, activeClusterId)
                val idx = intent.getIntExtra(AlarmIntentExtras.EXTRA_INSTANCE_INDEX, activeInstanceIndex)
                activeRingingClusterId = null
                stopAudioAndVibration()
                broadcastCloseUi()
                serviceScope.launch {
                    handleDismissInDb(cid, idx, forceCancelRemaining = false)
                    stopSelf()
                }
            }

            ACTION_IM_UP -> {
                val cid = intent.getLongExtra(AlarmIntentExtras.EXTRA_CLUSTER_ID, activeClusterId)
                val idx = intent.getIntExtra(AlarmIntentExtras.EXTRA_INSTANCE_INDEX, activeInstanceIndex)
                activeRingingClusterId = null
                stopAudioAndVibration()
                broadcastCloseUi()
                serviceScope.launch {
                    handleDismissInDb(cid, idx, forceCancelRemaining = true)
                    stopSelf()
                }
            }

            ACTION_SNOOZE -> {
                val cid = intent.getLongExtra(AlarmIntentExtras.EXTRA_CLUSTER_ID, activeClusterId)
                val iid = intent.getLongExtra(AlarmIntentExtras.EXTRA_INSTANCE_ID, activeInstanceId)
                val idx = intent.getIntExtra(AlarmIntentExtras.EXTRA_INSTANCE_INDEX, activeInstanceIndex)
                activeRingingClusterId = null
                stopAudioAndVibration()
                broadcastCloseUi()
                if (cid > 0L && iid > 0L) {
                    BurstAlarmScheduler(applicationContext).scheduleSnooze(
                        clusterId = cid,
                        instanceId = iid,
                        instanceIndex = idx,
                        snoozeMinutes = 5
                    )
                }
                stopSelf()
            }
        }

        return START_NOT_STICKY
    }

    private suspend fun handleDismissInDb(
        clusterId: Long,
        ringingIndex: Int,
        forceCancelRemaining: Boolean
    ) {
        if (clusterId <= 0L) return
        val dao = BurstDatabase.getInstance(applicationContext).alarmDao()
        val cluster = dao.getClusterById(clusterId)?.toDomain() ?: return
        val scheduler = BurstAlarmScheduler(applicationContext)

        val hasMore = ringingIndex + 1 < cluster.instances.size
        val shouldFinishCluster = forceCancelRemaining || cluster.autoCancelRemaining || !hasMore

        if (shouldFinishCluster) {
            // Cancel all remaining scheduled alarms in this burst
            scheduler.cancelCluster(cluster)

            if (cluster.repeatDays.isNotEmpty()) {
                // Repeating burst: reschedule for the next repeat weekday
                scheduler.scheduleCluster(cluster)
            } else {
                val remaining = (cluster.instances.size - ringingIndex - 1).coerceAtLeast(0)
                val reason = if (remaining > 0) "Auto-cancelled at #${ringingIndex + 1}" else "Completed"
                val statusUpdates = cluster.instances.mapIndexedNotNull { idx, inst ->
                    when {
                        idx == ringingIndex -> inst.id to AlarmStatus.DISMISSED
                        idx > ringingIndex -> inst.id to AlarmStatus.AUTO_CANCELLED
                        else -> null
                    }
                }
                dao.completeClusterWithStatuses(cluster.id, reason, statusUpdates)
            }
        } else {
            // Only dismiss this single instance; remaining burst instances stay scheduled
            cluster.instances.getOrNull(ringingIndex)?.let { inst ->
                dao.setInstanceEnabled(inst.id, false)
                dao.setInstanceStatus(inst.id, AlarmStatus.DISMISSED.name)
            }
            dao.getClusterById(cluster.id)?.toDomain()?.let { updated ->
                scheduler.scheduleCluster(updated)
            }
        }
    }

    private fun startAlarmAudioAndVibration(preferredUri: Uri? = null) {
        stopAudioAndVibration()

        val fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

        val candidates = listOfNotNull(preferredUri, fallbackUri).distinct()
        for (alarmUri in candidates) {
            try {
                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(applicationContext, alarmUri)
                    isLooping = true
                    prepare()
                    start()
                }
                break
            } catch (_: Exception) {
                runCatching { mediaPlayer?.release() }
                mediaPlayer = null
            }
        }

        try {
            val vibrator = getVibrator()
            val pattern = longArrayOf(0L, 600L, 400L, 600L, 800L)
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } catch (_: Exception) {
            // Ignore on devices without vibrator
        }
    }

    private fun stopAudioAndVibration() {
        try {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }

        try {
            getVibrator()?.cancel()
        } catch (_: Exception) {
        }

        releaseWakeLock()
    }

    private fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun acquireWakeLock() {
        releaseWakeLock()
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "BurstAlarm::RingingWakeLock"
        ).apply {
            acquire(10 * 60 * 1000L) // 10-minute safety cap
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {
        } finally {
            wakeLock = null
        }
    }

    private fun launchRingingActivity(clusterId: Long, instanceId: Long, instanceIndex: Int, isSnooze: Boolean) {
        val uiIntent = Intent(this, RingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmIntentExtras.EXTRA_CLUSTER_ID, clusterId)
            putExtra(AlarmIntentExtras.EXTRA_INSTANCE_ID, instanceId)
            putExtra(AlarmIntentExtras.EXTRA_INSTANCE_INDEX, instanceIndex)
            putExtra(AlarmIntentExtras.EXTRA_IS_SNOOZE, isSnooze)
        }
        try {
            startActivity(uiIntent)
        } catch (_: Exception) {
            // Full-screen intent in notification still displays on lock screen
        }
    }

    private fun broadcastCloseUi() {
        sendBroadcast(Intent(ACTION_CLOSE_RINGING_UI).setPackage(packageName))
    }

    private fun ensureNotificationChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Burst Alarm Ringing",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Full-screen alarm alerts"
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildRingingNotification(
        clusterId: Long,
        instanceId: Long,
        instanceIndex: Int,
        isSnooze: Boolean,
        allowSnooze: Boolean,
        subtitle: String,
        shortChipText: String = "Alarm"
    ): Notification {
        val fullScreenIntent = Intent(this, RingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmIntentExtras.EXTRA_CLUSTER_ID, clusterId)
            putExtra(AlarmIntentExtras.EXTRA_INSTANCE_ID, instanceId)
            putExtra(AlarmIntentExtras.EXTRA_INSTANCE_INDEX, instanceIndex)
            putExtra(AlarmIntentExtras.EXTRA_IS_SNOOZE, isSnooze)
        }
        val fullScreenPending = PendingIntent.getActivity(
            this,
            10,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(this, AlarmRingingService::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(AlarmIntentExtras.EXTRA_CLUSTER_ID, clusterId)
            putExtra(AlarmIntentExtras.EXTRA_INSTANCE_ID, instanceId)
            putExtra(AlarmIntentExtras.EXTRA_INSTANCE_INDEX, instanceIndex)
        }
        val snoozePending = PendingIntent.getService(
            this,
            11,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(this, AlarmRingingService::class.java).apply {
            action = ACTION_DISMISS
            putExtra(AlarmIntentExtras.EXTRA_CLUSTER_ID, clusterId)
            putExtra(AlarmIntentExtras.EXTRA_INSTANCE_INDEX, instanceIndex)
        }
        val dismissPending = PendingIntent.getService(
            this,
            12,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setColor(NotificationPriorityHelper.accentColor(this))
            .setContentTitle("Burst Alarm")
            .setContentText(subtitle)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setSortKey(NotificationPriorityHelper.SORT_RINGING_ALARM)
            .setFullScreenIntent(fullScreenPending, true)
            .setContentIntent(fullScreenPending)
            .requestLiveUpdatePromotion(shortCriticalText = shortChipText)
        if (allowSnooze) {
            builder.addAction(0, "Snooze +5m", snoozePending)
        }
        return builder
            .addAction(0, "Dismiss", dismissPending)
            .build()
    }

    override fun onDestroy() {
        activeRingingClusterId = null
        broadcastCloseUi()
        stopAudioAndVibration()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "burst_alarm_ringing_v1"
        const val NOTIFICATION_ID = 7001

        const val ACTION_START_RINGING = "com.roiguri.burstalarm.ACTION_START_RINGING"
        const val ACTION_DISMISS = "com.roiguri.burstalarm.ACTION_DISMISS"
        const val ACTION_IM_UP = "com.roiguri.burstalarm.ACTION_IM_UP"
        const val ACTION_SNOOZE = "com.roiguri.burstalarm.ACTION_SNOOZE"
        const val ACTION_CLOSE_RINGING_UI = "com.roiguri.burstalarm.ACTION_CLOSE_RINGING_UI"

        @Volatile
        var activeRingingClusterId: Long? = null
    }
}
