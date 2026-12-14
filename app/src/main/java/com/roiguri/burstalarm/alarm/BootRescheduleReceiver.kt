package com.roiguri.burstalarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.roiguri.burstalarm.data.local.BurstDatabase
import com.roiguri.burstalarm.timer.ActiveTimerNotifier
import com.roiguri.burstalarm.timer.TimerScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootRescheduleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = BurstDatabase.getInstance(appContext)
                val clusters = db.alarmDao().getAllClustersOnce().map { it.toDomain() }
                BurstAlarmScheduler(appContext).rescheduleAll(clusters)

                val timers = db.timerDao().getAllTimersOnce().map { it.toDomain() }
                TimerScheduler(appContext).rescheduleAll(timers)
                ActiveTimerNotifier.sync(appContext, timers)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
    }
}
