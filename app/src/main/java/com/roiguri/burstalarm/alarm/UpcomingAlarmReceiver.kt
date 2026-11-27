package com.roiguri.burstalarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.roiguri.burstalarm.data.local.BurstDatabase
import com.roiguri.burstalarm.model.AlarmStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class UpcomingAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val clusterId = intent.getLongExtra(AlarmIntentExtras.EXTRA_CLUSTER_ID, -1L)
        val instanceId = intent.getLongExtra(AlarmIntentExtras.EXTRA_INSTANCE_ID, -1L)
        if (clusterId <= 0L) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = BurstDatabase.getInstance(appContext).alarmDao()
                val scheduler = BurstAlarmScheduler(appContext)
                val cluster = dao.getClusterById(clusterId)?.toDomain()

                when (action) {
                    ACTION_SHOW_UPCOMING -> {
                        if (cluster == null || cluster.isArchived || !cluster.isEnabled) {
                            UpcomingAlarmNotifier.cancel(appContext, clusterId)
                            return@launch
                        }
                        val targetInstance = cluster.instances.find { it.id == instanceId && it.isEnabled }
                            ?: cluster.instances.firstOrNull { it.isEnabled }
                        if (targetInstance != null) {
                            UpcomingAlarmNotifier.show(appContext, cluster, targetInstance)
                        } else {
                            UpcomingAlarmNotifier.cancel(appContext, clusterId)
                        }
                    }

                    ACTION_DISMISS_ONE -> {
                        UpcomingAlarmNotifier.cancel(appContext, clusterId)
                        if (cluster == null) return@launch

                        val remainingAfter = cluster.instances.count { it.isEnabled && it.id != instanceId }
                        if (remainingAfter > 0) {
                            // Disable just this single upcoming instance and re-sync remaining burst
                            if (instanceId > 0L) {
                                dao.setInstanceEnabled(instanceId, false)
                                dao.setInstanceStatus(instanceId, AlarmStatus.DISMISSED.name)
                            }
                            dao.getClusterById(clusterId)?.toDomain()?.let { updated ->
                                scheduler.scheduleCluster(updated)
                            }
                        } else {
                            // Last (or only) alarm in the cluster -> finish or reschedule repeating
                            scheduler.cancelCluster(cluster)
                            if (cluster.repeatDays.isNotEmpty()) {
                                // Skip today's occurrence by scheduling from tomorrow
                                val tomorrowMillis = System.currentTimeMillis() + 24 * 60 * 60 * 1000L
                                scheduler.scheduleCluster(cluster, nowMillis = tomorrowMillis)
                            } else {
                                val updates = if (instanceId > 0L) {
                                    listOf(instanceId to AlarmStatus.DISMISSED)
                                } else {
                                    emptyList()
                                }
                                dao.completeClusterWithStatuses(clusterId, "Dismissed early", updates)
                            }
                        }
                    }

                    ACTION_DISMISS_BURST -> {
                        UpcomingAlarmNotifier.cancel(appContext, clusterId)
                        if (cluster == null) return@launch

                        scheduler.cancelCluster(cluster)
                        if (cluster.repeatDays.isNotEmpty()) {
                            // Repeating burst: skip today and schedule next weekday
                            val tomorrowMillis = System.currentTimeMillis() + 24 * 60 * 60 * 1000L
                            scheduler.scheduleCluster(cluster, nowMillis = tomorrowMillis)
                        } else {
                            val updates = cluster.instances
                                .filter { it.isEnabled }
                                .map { it.id to AlarmStatus.AUTO_CANCELLED }
                            dao.completeClusterWithStatuses(clusterId, "Burst dismissed early", updates)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_SHOW_UPCOMING = "com.roiguri.burstalarm.ACTION_SHOW_UPCOMING"
        const val ACTION_DISMISS_ONE = "com.roiguri.burstalarm.ACTION_DISMISS_ONE"
        const val ACTION_DISMISS_BURST = "com.roiguri.burstalarm.ACTION_DISMISS_BURST"
    }
}
