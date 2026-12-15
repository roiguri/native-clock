package com.roiguri.burstalarm.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import com.roiguri.burstalarm.MainActivity
import com.roiguri.burstalarm.model.TimerItem
import com.roiguri.burstalarm.model.TimerMath
import com.roiguri.burstalarm.model.TimerStatus
import com.roiguri.burstalarm.ui.navigation.BurstDestination

/**
 * Posts and synchronizes Android 16 Live Update (Promoted Ongoing) notifications for
 * active timers: displays the live countdown chip in the status bar, stays expanded at
 * the top of the shade with full-width native pill buttons (Pause + Add 1 min while
 * running; Resume + Delete while paused).
 */
object ActiveTimerNotifier {

    const val CHANNEL_ID = "burst_timer_active_v1"
    private const val NOTIFICATION_ID_BASE = 9000
    private const val NOTIFICATION_ID_MAX = 9999
    private const val EXTRA_REQUEST_PROMOTED_ONGOING = "android.requestPromotedOngoing"
    private const val EXTRA_SHORT_CRITICAL_TEXT = "android.shortCriticalText"

    fun notificationId(timerId: Long): Int =
        NOTIFICATION_ID_BASE + ((timerId and 0x000003FFL).toInt()).coerceAtLeast(1)

    fun sync(context: Context, timers: List<TimerItem>) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val activeNonRinging = timers.filter {
            it.status == TimerStatus.RUNNING || it.status == TimerStatus.PAUSED
        }
        val expectedIds = activeNonRinging.map { notificationId(it.id) }.toSet()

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
        val nowEpoch = System.currentTimeMillis()
        val remainingMs = timer.currentRemainingMs(nowEpoch)
        val durationLabel = TimerMath.formatPresetDuration((timer.initialDurationMs / 1000L).toInt())

        val title = if (timer.label.isNotBlank()) timer.label else "$durationLabel timer"
        val contentText = if (isRunning) {
            if (timer.label.isNotBlank()) "$durationLabel timer" else "Timer running"
        } else {
            "Timer paused · ${TimerMath.formatCountdown(remainingMs)}"
        }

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

        val secondaryAction = if (isRunning) {
            ActiveTimerActionReceiver.ACTION_ADD_ONE_MINUTE
        } else {
            ActiveTimerActionReceiver.ACTION_DELETE
        }
        val secondaryLabel = if (isRunning) "Add 1 min" else "Delete"
        val secondaryPending = buildActionPendingIntent(context, notifId * 10 + 2, secondaryAction, timer.id)

        val promotedExtras = Bundle().apply {
            putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING, true)
            if (!isRunning) {
                putString(EXTRA_SHORT_CRITICAL_TEXT, TimerMath.formatCountdown(remainingMs))
            }
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(contentText)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setContentIntent(openAppPending)
            .addExtras(promotedExtras)
            .addAction(0, if (isRunning) "Pause" else "Resume", togglePending)
            .addAction(0, secondaryLabel, secondaryPending)

        if (isRunning) {
            builder
                .setWhen(nowEpoch + remainingMs)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
        } else {
            builder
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
