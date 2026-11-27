package com.roiguri.burstalarm.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.roiguri.burstalarm.MainActivity
import com.roiguri.burstalarm.model.AlarmCluster
import com.roiguri.burstalarm.ui.alarms.PolarDialMath
import java.util.Calendar
import java.util.TimeZone

object AlarmIntentExtras {
    const val EXTRA_CLUSTER_ID = "extra_cluster_id"
    const val EXTRA_INSTANCE_ID = "extra_instance_id"
    const val EXTRA_INSTANCE_INDEX = "extra_instance_index"
    const val EXTRA_IS_SNOOZE = "extra_is_snooze"
}

class BurstAlarmScheduler(private val context: Context) {

    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleCluster(cluster: AlarmCluster, nowMillis: Long = System.currentTimeMillis()) {
        cancelCluster(cluster)
        if (cluster.isArchived || !cluster.isEnabled) return

        var earliestTrigger = Long.MAX_VALUE
        var earliestInstanceId = -1L
        var earliestInstance = cluster.instances.firstOrNull { it.isEnabled }

        cluster.instances.forEachIndexed { idx, inst ->
            if (!inst.isEnabled) return@forEachIndexed
            val triggerAt = computeNextTriggerMillis(
                minuteOfDay = inst.minuteOfDay,
                repeatDays = cluster.repeatDays,
                nowMillis = nowMillis
            )
            if (triggerAt < earliestTrigger) {
                earliestTrigger = triggerAt
                earliestInstanceId = inst.id
                earliestInstance = inst
            }
            scheduleExact(
                requestCode = instanceRequestCode(inst.id),
                triggerAtMillis = triggerAt,
                clusterId = cluster.id,
                instanceId = inst.id,
                instanceIndex = idx,
                isSnooze = false
            )
        }

        // Schedule or immediately post the silent Upcoming Alarm notice (30m lead time)
        val nextInst = earliestInstance
        if (nextInst != null && earliestInstanceId > 0L && earliestTrigger < Long.MAX_VALUE) {
            val leadTriggerAt = earliestTrigger - UPCOMING_LEAD_MS
            if (leadTriggerAt <= nowMillis) {
                UpcomingAlarmNotifier.show(context, cluster, nextInst)
            } else {
                scheduleUpcomingNotice(
                    clusterId = cluster.id,
                    instanceId = earliestInstanceId,
                    triggerAtMillis = leadTriggerAt
                )
            }
        }
    }

    fun scheduleSnooze(
        clusterId: Long,
        instanceId: Long,
        instanceIndex: Int,
        snoozeMinutes: Int = 5,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val triggerAt = nowMillis + snoozeMinutes * 60_000L
        scheduleExact(
            requestCode = snoozeRequestCode(instanceId),
            triggerAtMillis = triggerAt,
            clusterId = clusterId,
            instanceId = instanceId,
            instanceIndex = instanceIndex,
            isSnooze = true
        )
    }

    fun cancelCluster(cluster: AlarmCluster) {
        cluster.instances.forEach { inst ->
            cancelInstance(inst.id)
        }
        cancelUpcomingNotice(cluster.id)
        UpcomingAlarmNotifier.cancel(context, cluster.id)
    }

    fun cancelInstance(instanceId: Long) {
        cancelRequestCode(instanceRequestCode(instanceId))
        cancelRequestCode(snoozeRequestCode(instanceId))
    }

    fun rescheduleAll(clusters: List<AlarmCluster>, nowMillis: Long = System.currentTimeMillis()) {
        clusters.forEach { cluster ->
            scheduleCluster(cluster, nowMillis)
        }
    }

    private fun scheduleExact(
        requestCode: Int,
        triggerAtMillis: Long,
        clusterId: Long,
        instanceId: Long,
        instanceIndex: Int,
        isSnooze: Boolean
    ) {
        val triggerIntent = Intent(context, AlarmTriggerReceiver::class.java).apply {
            action = AlarmTriggerReceiver.ACTION_ALARM_TRIGGER
            putExtra(AlarmIntentExtras.EXTRA_CLUSTER_ID, clusterId)
            putExtra(AlarmIntentExtras.EXTRA_INSTANCE_ID, instanceId)
            putExtra(AlarmIntentExtras.EXTRA_INSTANCE_INDEX, instanceIndex)
            putExtra(AlarmIntentExtras.EXTRA_IS_SNOOZE, isSnooze)
        }
        val operation = PendingIntent.getBroadcast(
            context,
            requestCode,
            triggerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
        try {
            alarmManager.setAlarmClock(info, operation)
        } catch (_: SecurityException) {
            // Fallback if exact alarm permission was revoked by the user
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
        }
    }

    private fun cancelRequestCode(requestCode: Int) {
        val intent = Intent(context, AlarmTriggerReceiver::class.java).apply {
            action = AlarmTriggerReceiver.ACTION_ALARM_TRIGGER
        }
        val existing = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }

    private fun scheduleUpcomingNotice(
        clusterId: Long,
        instanceId: Long,
        triggerAtMillis: Long
    ) {
        val intent = Intent(context, UpcomingAlarmReceiver::class.java).apply {
            action = UpcomingAlarmReceiver.ACTION_SHOW_UPCOMING
            putExtra(AlarmIntentExtras.EXTRA_CLUSTER_ID, clusterId)
            putExtra(AlarmIntentExtras.EXTRA_INSTANCE_ID, instanceId)
        }
        val operation = PendingIntent.getBroadcast(
            context,
            upcomingRequestCode(clusterId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
    }

    private fun cancelUpcomingNotice(clusterId: Long) {
        val intent = Intent(context, UpcomingAlarmReceiver::class.java).apply {
            action = UpcomingAlarmReceiver.ACTION_SHOW_UPCOMING
        }
        val existing = PendingIntent.getBroadcast(
            context,
            upcomingRequestCode(clusterId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }

    companion object {
        private const val SNOOZE_CODE_OFFSET = 1_000_000
        private const val UPCOMING_CODE_OFFSET = 2_000_000
        const val UPCOMING_LEAD_MS = 60 * 60 * 1000L // 1 hour before next alarm

        fun instanceRequestCode(instanceId: Long): Int =
            ((instanceId and 0x000FFFFFL).toInt()).coerceAtLeast(1)

        fun snoozeRequestCode(instanceId: Long): Int =
            SNOOZE_CODE_OFFSET + instanceRequestCode(instanceId)

        fun upcomingRequestCode(clusterId: Long): Int =
            UPCOMING_CODE_OFFSET + ((clusterId and 0x000FFFFFL).toInt()).coerceAtLeast(1)

        /**
         * Computes the next strictly-future epoch millis for [minuteOfDay] (0..1439)
         * respecting [repeatDays] (Calendar.SUNDAY=1..Calendar.SATURDAY=7).
         */
        fun computeNextTriggerMillis(
            minuteOfDay: Int,
            repeatDays: Set<Int>,
            nowMillis: Long,
            timeZone: TimeZone = TimeZone.getDefault()
        ): Long {
            val norm = PolarDialMath.mod1440(minuteOfDay)
            val hour = norm / 60
            val minute = norm % 60

            val candidate = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            if (repeatDays.isEmpty()) {
                if (candidate.timeInMillis <= nowMillis) {
                    candidate.add(Calendar.DAY_OF_YEAR, 1)
                }
                return candidate.timeInMillis
            }

            for (dayOffset in 0..7) {
                val test = (candidate.clone() as Calendar).apply {
                    if (dayOffset > 0) add(Calendar.DAY_OF_YEAR, dayOffset)
                }
                val dow = test.get(Calendar.DAY_OF_WEEK)
                if (dow in repeatDays && test.timeInMillis > nowMillis) {
                    return test.timeInMillis
                }
            }

            // Fallback (unreachable when repeatDays contains valid Calendar days)
            candidate.add(Calendar.DAY_OF_YEAR, 1)
            return candidate.timeInMillis
        }
    }
}
