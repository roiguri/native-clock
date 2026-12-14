package com.roiguri.burstalarm.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.roiguri.burstalarm.MainActivity
import com.roiguri.burstalarm.model.TimerItem
import com.roiguri.burstalarm.model.TimerMath
import com.roiguri.burstalarm.model.TimerStatus
import com.roiguri.burstalarm.ui.navigation.BurstDestination

/**
 * Posts and synchronizes silent, ongoing Android notification-shade cards for active
 * (running and paused) timers, using Android's native live countdown chronometer
 * and quick inline actions (Pause/Resume, +1:00, Delete).
 */
object ActiveTimerNotifier {

    const val CHANNEL_ID = "burst_timer_active_v1"
    private const val NOTIFICATION_ID_BASE = 9000
    private const val NOTIFICATION_ID_MAX = 9999

    fun notificationId(timerId: Long): Int =
        NOTIFICATION_ID_BASE + ((timerId and 0x000003FFL).toInt()).coerceAtLeast(1)

    fun sync(context: Context, timers: List<TimerItem>) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val activeNonRinging = timers.filter {
            it.status == TimerStatus.RUNNING || it.status == TimerStatus.PAUSED
        }
        val expectedIds = activeNonRinging.map { notificationId(it.id) }.toSet()

        // Cancel stale timer notifications that were deleted or transitioned to ringing
        runCatching {
            nm.activeNotifications.forEach { sbn ->
                if (sbn.id in NOTIFICATION_ID_BASE..NOTIFICATION_ID_MAX && sbn.id !in expectedIds) {
                    nm.cancel(sbn.id)
                }
            }
        }

        if (activeNonRinging.isEmpty()) return
        ensureChannel(context)

        activeNonRinging.forEach { timer ->
            nm.notify(notificationId(timer.id), buildNotification(context, timer))
        }
    }

    fun cancel(context: Context, timerId: Long) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(notificationId(timerId))
    }

    private fun buildNotification(context: Context, timer: TimerItem): Notification {
        val notifId = notificationId(timer.id)
        val isRunning = timer.status == TimerStatus.RUNNING
        val title = timer.label.ifBlank { "Timer" }

        val openAppPending = PendingIntent.getActivity(
            context,
            notifId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.EXTRA_START_DESTINATION, BurstDestination.TIMERS.name)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleAction = if (isRunning) {
            ActiveTimerActionReceiver.ACTION_PAUSE
        } else {
            ActiveTimerActionReceiver.ACTION_RESUME
        }
        val togglePending = buildActionPendingIntent(context, notifId * 10 + 1, toggleAction, timer.id)
        val addOnePending = buildActionPendingIntent(
            context,
            notifId * 10 + 2,
            ActiveTimerActionReceiver.ACTION_ADD_ONE_MINUTE,
            timer.id
        )
        val deletePending = buildActionPendingIntent(
            context,
            notifId * 10 + 3,
            ActiveTimerActionReceiver.ACTION_DELETE,
            timer.id
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setContentIntent(openAppPending)
            .addAction(0, if (isRunning) "Pause" else "Resume", togglePending)
            .addAction(0, "+1:00", addOnePending)
            .addAction(0, "Delete", deletePending)

        if (isRunning) {
            builder
                .setContentText("Running · ${TimerMath.formatPresetDuration((timer.initialDurationMs / 1000L).toInt())}")
                .setWhen(timer.endEpochMs)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
        } else {
            builder
                .setContentText("Paused · ${TimerMath.formatCountdown(timer.remainingMs)}")
                .setShowWhen(false)
                .setUsesChronometer(false)
        }

        return builder.build()
    }

    private fun buildActionPendingIntent(
        context: Context,
        requestCode: Int,
        action: String,
        timerId: Long
    ): PendingIntent {
        val intent = Intent(context, ActiveTimerActionReceiver::class.java).apply {
            this.action = action
            putExtra(TimerIntentExtras.EXTRA_TIMER_ID, timerId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Active Timers",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Live countdown notifications for running and paused timers"
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(channel)
    }
}
