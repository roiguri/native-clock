package com.roiguri.burstalarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class AlarmTriggerReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_ALARM_TRIGGER) return

        val clusterId = intent.getLongExtra(AlarmIntentExtras.EXTRA_CLUSTER_ID, -1L)
        val instanceId = intent.getLongExtra(AlarmIntentExtras.EXTRA_INSTANCE_ID, -1L)
        val instanceIndex = intent.getIntExtra(AlarmIntentExtras.EXTRA_INSTANCE_INDEX, 0)
        val isSnooze = intent.getBooleanExtra(AlarmIntentExtras.EXTRA_IS_SNOOZE, false)
        if (clusterId <= 0L) return

        val serviceIntent = Intent(context, AlarmRingingService::class.java).apply {
            action = AlarmRingingService.ACTION_START_RINGING
            putExtra(AlarmIntentExtras.EXTRA_CLUSTER_ID, clusterId)
            putExtra(AlarmIntentExtras.EXTRA_INSTANCE_ID, instanceId)
            putExtra(AlarmIntentExtras.EXTRA_INSTANCE_INDEX, instanceIndex)
            putExtra(AlarmIntentExtras.EXTRA_IS_SNOOZE, isSnooze)
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }

    companion object {
        const val ACTION_ALARM_TRIGGER = "com.roiguri.burstalarm.ACTION_ALARM_TRIGGER"
    }
}
