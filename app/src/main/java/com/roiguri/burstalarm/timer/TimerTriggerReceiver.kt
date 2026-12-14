package com.roiguri.burstalarm.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class TimerTriggerReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TimerIntentExtras.ACTION_TIMER_EXPIRED) return
        val timerId = intent.getLongExtra(TimerIntentExtras.EXTRA_TIMER_ID, -1L)
        if (timerId <= 0L) return
        val label = intent.getStringExtra(TimerIntentExtras.EXTRA_TIMER_LABEL).orEmpty()

        val serviceIntent = Intent(context, TimerRingingService::class.java).apply {
            action = TimerRingingService.ACTION_START_RINGING
            putExtra(TimerIntentExtras.EXTRA_TIMER_ID, timerId)
            putExtra(TimerIntentExtras.EXTRA_TIMER_LABEL, label)
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }
}
