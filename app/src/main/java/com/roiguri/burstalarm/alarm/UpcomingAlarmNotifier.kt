package com.roiguri.burstalarm.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.roiguri.burstalarm.MainActivity
import com.roiguri.burstalarm.NotificationPriorityHelper
import com.roiguri.burstalarm.NotificationPriorityHelper.requestLiveUpdatePromotion
import com.roiguri.burstalarm.model.AlarmCluster
import com.roiguri.burstalarm.model.AlarmInstance
import com.roiguri.burstalarm.ui.alarms.PolarDialMath

object UpcomingAlarmNotifier {

    const val CHANNEL_ID = "burst_alarm_upcoming_v1"
    private const val NOTIFICATION_ID_BASE = 8000

    fun notificationId(clusterId: Long): Int =
        NOTIFICATION_ID_BASE + ((clusterId and 0x0000FFFFL).toInt()).coerceAtLeast(1)

    fun show(
        context: Context,
        cluster: AlarmCluster,
        nextInstance: AlarmInstance
    ) {
        ensureChannel(context)

        val timeText = PolarDialMath.formatTime24h(nextInstance.minuteOfDay)
        val remainingEnabled = cluster.instances.count { it.isEnabled }
        val isMultiRemaining = remainingEnabled > 1

        val title = if (isMultiRemaining) {
            "Upcoming burst · $timeText"
        } else {
            "Upcoming alarm · $timeText"
        }

        val contentText = if (isMultiRemaining) {
            "$remainingEnabled alarms remaining (${PolarDialMath.formatTime24h(cluster.firstMinute)} → ${PolarDialMath.formatTime24h(cluster.lastMinute)})"
        } else {
            "Alarm set for $timeText"
        }

        val openAppPending = PendingIntent.getActivity(
            context,
            notificationId(cluster.id),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissOneIntent = Intent(context, UpcomingAlarmReceiver::class.java).apply {
            action = UpcomingAlarmReceiver.ACTION_DISMISS_ONE
            putExtra(AlarmIntentExtras.EXTRA_CLUSTER_ID, cluster.id)
            putExtra(AlarmIntentExtras.EXTRA_INSTANCE_ID, nextInstance.id)
        }
        val dismissOnePending = PendingIntent.getBroadcast(
            context,
            notificationId(cluster.id) * 10 + 1,
            dismissOneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setColor(NotificationPriorityHelper.accentColor(context))
            .setContentTitle(title)
            .setContentText(contentText)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setSortKey(NotificationPriorityHelper.SORT_UPCOMING_ALARM)
            .setContentIntent(openAppPending)
            .requestLiveUpdatePromotion(shortCriticalText = timeText)

        if (isMultiRemaining) {
            val dismissBurstIntent = Intent(context, UpcomingAlarmReceiver::class.java).apply {
                action = UpcomingAlarmReceiver.ACTION_DISMISS_BURST
                putExtra(AlarmIntentExtras.EXTRA_CLUSTER_ID, cluster.id)
            }
            val dismissBurstPending = PendingIntent.getBroadcast(
                context,
                notificationId(cluster.id) * 10 + 2,
                dismissBurstIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder
                .addAction(0, "Dismiss $timeText", dismissOnePending)
                .addAction(0, "Dismiss burst", dismissBurstPending)
        } else {
            builder.addAction(0, "Dismiss", dismissOnePending)
        }

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(notificationId(cluster.id), builder.build())
    }

    fun cancel(context: Context, clusterId: Long) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(notificationId(clusterId))
    }

    private fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Upcoming Alarms",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Silent notice before an upcoming alarm or burst with quick dismiss actions"
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(channel)
    }
}
