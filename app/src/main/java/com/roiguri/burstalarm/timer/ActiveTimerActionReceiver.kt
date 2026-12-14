package com.roiguri.burstalarm.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.roiguri.burstalarm.data.TimerRepository
import com.roiguri.burstalarm.data.local.BurstDatabase
import com.roiguri.burstalarm.model.TimerStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ActiveTimerActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val timerId = intent.getLongExtra(TimerIntentExtras.EXTRA_TIMER_ID, -1L)
        if (timerId <= 0L) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = TimerRepository(BurstDatabase.getInstance(appContext).timerDao())
                val scheduler = TimerScheduler(appContext)
                val timer = repo.getTimerById(timerId)

                when (action) {
                    ACTION_PAUSE -> if (timer != null && timer.status == TimerStatus.RUNNING) {
                        scheduler.cancelTimer(timer.id)
                        repo.pauseTimer(timer)
                    }
                    ACTION_RESUME -> if (timer != null && timer.status == TimerStatus.PAUSED) {
                        val resumed = repo.resumeTimer(timer)
                        scheduler.scheduleTimer(resumed)
                    }
                    ACTION_ADD_ONE_MINUTE -> if (timer != null) {
                        val updated = repo.addOneMinute(timer)
                        if (updated.status == TimerStatus.RUNNING) {
                            scheduler.scheduleTimer(updated)
                        }
                    }
                    ACTION_DELETE -> {
                        scheduler.cancelTimer(timerId)
                        repo.deleteTimer(timerId)
                    }
                }
                ActiveTimerNotifier.sync(appContext, repo.getAllTimersOnce())
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_PAUSE = "com.roiguri.burstalarm.timer.NOTIF_PAUSE"
        const val ACTION_RESUME = "com.roiguri.burstalarm.timer.NOTIF_RESUME"
        const val ACTION_ADD_ONE_MINUTE = "com.roiguri.burstalarm.timer.NOTIF_ADD_ONE_MINUTE"
        const val ACTION_DELETE = "com.roiguri.burstalarm.timer.NOTIF_DELETE"
    }
}
