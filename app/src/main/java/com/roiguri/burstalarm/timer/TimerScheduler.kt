package com.roiguri.burstalarm.timer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.roiguri.burstalarm.model.TimerItem
import com.roiguri.burstalarm.model.TimerStatus

object TimerIntentExtras {
    const val ACTION_TIMER_EXPIRED = "com.roiguri.burstalarm.ACTION_TIMER_EXPIRED"
    const val EXTRA_TIMER_ID = "extra_timer_id"
    const val EXTRA_TIMER_LABEL = "extra_timer_label"
}

class TimerScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleTimer(timer: TimerItem) {
        if (timer.status != TimerStatus.RUNNING || timer.endEpochMs <= 0L) {
            cancelTimer(timer.id)
            return
        }
        val pi = buildPendingIntent(timer.id, timer.label)
        val triggerAt = maxOf(timer.endEpochMs, System.currentTimeMillis() + 250L)

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun cancelTimer(timerId: Long) {
        val pi = buildPendingIntent(timerId, "")
        alarmManager.cancel(pi)
        pi.cancel()
    }

    fun rescheduleAll(timers: List<TimerItem>, nowEpochMs: Long = System.currentTimeMillis()) {
        timers.forEach { timer ->
            if (timer.status == TimerStatus.RUNNING) {
                if (timer.endEpochMs <= nowEpochMs) {
                    scheduleTimer(timer.copy(endEpochMs = nowEpochMs + 500L))
                } else {
                    scheduleTimer(timer)
                }
            } else {
                cancelTimer(timer.id)
            }
        }
    }

    private fun buildPendingIntent(timerId: Long, label: String): PendingIntent {
        val intent = Intent(context, TimerTriggerReceiver::class.java).apply {
            action = TimerIntentExtras.ACTION_TIMER_EXPIRED
            putExtra(TimerIntentExtras.EXTRA_TIMER_ID, timerId)
            putExtra(TimerIntentExtras.EXTRA_TIMER_LABEL, label)
        }
        val requestCode = (timerId.toInt() and 0x0FFFFFFF) or 0x40000000
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
