package com.roiguri.burstalarm.data

import com.roiguri.burstalarm.alarm.BurstAlarmScheduler
import com.roiguri.burstalarm.data.local.AlarmClusterEntity
import com.roiguri.burstalarm.data.local.AlarmDao
import com.roiguri.burstalarm.data.local.RepeatDaysMask
import com.roiguri.burstalarm.data.preferences.UserPreferences
import com.roiguri.burstalarm.data.preferences.UserPreferencesRepository
import com.roiguri.burstalarm.model.AlarmCluster
import com.roiguri.burstalarm.model.AlarmStatus
import com.roiguri.burstalarm.model.BurstPreset
import com.roiguri.burstalarm.model.TimeFormatMode
import com.roiguri.burstalarm.ui.alarms.PolarDialMath
import com.roiguri.burstalarm.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class AlarmRepository(
    private val dao: AlarmDao,
    private val prefsRepo: UserPreferencesRepository,
    private val scheduler: BurstAlarmScheduler
) {
    val clustersFlow: Flow<List<AlarmCluster>> = dao.observeAllClusters()
        .map { list -> list.map { it.toDomain() } }

    val preferencesFlow: Flow<UserPreferences> = prefsRepo.preferencesFlow

    /**
     * Marks initial launch setup complete (without seeding any demo alarms) and syncs
     * AlarmManager for all existing active clusters.
     */
    suspend fun seedInitialDataIfNeeded() {
        val prefs = prefsRepo.preferencesFlow.first()
        if (!prefs.hasSeededInitialData) {
            prefsRepo.markInitialDataSeeded()
        }
        syncAllScheduledAlarms()
    }

    suspend fun syncAllScheduledAlarms() {
        val all = dao.getAllClustersOnce().map { it.toDomain() }
        scheduler.rescheduleAll(all)
    }

    suspend fun insertCluster(
        startTimeMinutes: Int,
        intervalMinutes: Int,
        minutes: List<Int>,
        enabledFlags: List<Boolean> = emptyList(),
        label: String = "",
        repeatDays: Set<Int> = emptySet()
    ): Long {
        val id = dao.insertClusterWithInstances(
            cluster = AlarmClusterEntity(
                startTimeMinutes = startTimeMinutes,
                intervalMinutes = intervalMinutes,
                isEnabled = true,
                autoCancelRemaining = false,
                repeatDaysMask = RepeatDaysMask.toMask(repeatDays),
                label = label.trim()
            ),
            minutes = minutes,
            enabledFlags = enabledFlags
        )
        dao.getClusterById(id)?.toDomain()?.let { scheduler.scheduleCluster(it) }
        return id
    }

    suspend fun replaceClusters(
        replaceIds: List<Long>,
        startTimeMinutes: Int,
        intervalMinutes: Int,
        minutes: List<Int>,
        label: String = "",
        repeatDays: Set<Int> = emptySet()
    ): Long {
        for (oldId in replaceIds) {
            dao.getClusterById(oldId)?.toDomain()?.let { scheduler.cancelCluster(it) }
        }
        val newId = dao.replaceClustersWithNew(
            replaceIds = replaceIds,
            newCluster = AlarmClusterEntity(
                startTimeMinutes = startTimeMinutes,
                intervalMinutes = intervalMinutes,
                isEnabled = true,
                autoCancelRemaining = false,
                repeatDaysMask = RepeatDaysMask.toMask(repeatDays),
                label = label.trim()
            ),
            minutes = minutes
        )
        dao.getClusterById(newId)?.toDomain()?.let { scheduler.scheduleCluster(it) }
        return newId
    }

    suspend fun setClusterEnabled(clusterId: Long, enabled: Boolean) {
        dao.setClusterEnabled(clusterId, enabled)
        dao.getClusterById(clusterId)?.toDomain()?.let { scheduler.scheduleCluster(it) }
    }

    suspend fun reenableCluster(clusterId: Long) {
        dao.reenableCluster(clusterId)
        dao.getClusterById(clusterId)?.toDomain()?.let { scheduler.scheduleCluster(it) }
    }

    suspend fun setInstanceEnabled(clusterId: Long, instanceId: Long, enabled: Boolean) {
        dao.setInstanceEnabled(instanceId, enabled)
        dao.getClusterById(clusterId)?.toDomain()?.let { scheduler.scheduleCluster(it) }
    }

    suspend fun setRepeatDays(clusterId: Long, repeatDays: Set<Int>) {
        dao.setRepeatDaysMask(clusterId, RepeatDaysMask.toMask(repeatDays))
        dao.getClusterById(clusterId)?.toDomain()?.let { scheduler.scheduleCluster(it) }
    }

    suspend fun setClusterLabel(clusterId: Long, label: String) {
        dao.setClusterLabel(clusterId, label.trim())
    }

    suspend fun setAutoCancel(clusterId: Long, autoCancel: Boolean) {
        dao.setAutoCancel(clusterId, autoCancel)
    }

    suspend fun updateClusterTime(cluster: AlarmCluster, newStartMin: Int) {
        val normStart = PolarDialMath.mod1440(newStartMin)
        val delta = normStart - cluster.startTimeMinutes
        val updatedInstances = cluster.instances.map { inst ->
            inst.id to PolarDialMath.mod1440(inst.minuteOfDay + delta)
        }
        dao.updateClusterStartTime(cluster.id, normStart, updatedInstances)
        dao.getClusterById(cluster.id)?.toDomain()?.let { scheduler.scheduleCluster(it) }
    }

    suspend fun updateClusterSchedule(
        clusterId: Long,
        startTimeMinutes: Int,
        intervalMinutes: Int,
        minutes: List<Int>,
        enabledFlags: List<Boolean> = emptyList(),
        deleteOtherIds: List<Long> = emptyList(),
        repeatDays: Set<Int>? = null,
        label: String? = null
    ) {
        dao.getClusterById(clusterId)?.toDomain()?.let { scheduler.cancelCluster(it) }
        for (otherId in deleteOtherIds) {
            if (otherId != clusterId) {
                dao.getClusterById(otherId)?.toDomain()?.let { scheduler.cancelCluster(it) }
            }
        }
        val toDelete = deleteOtherIds.filter { it != clusterId }
        if (toDelete.isNotEmpty()) {
            dao.deleteClustersByIds(toDelete)
        }
        dao.updateClusterSchedule(
            clusterId = clusterId,
            startMin = startTimeMinutes,
            intervalMin = intervalMinutes,
            minutes = minutes,
            enabledFlags = enabledFlags
        )
        if (repeatDays != null) {
            dao.setRepeatDaysMask(clusterId, RepeatDaysMask.toMask(repeatDays))
        }
        if (label != null) {
            dao.setClusterLabel(clusterId, label.trim())
        }
        dao.getClusterById(clusterId)?.toDomain()?.let { scheduler.scheduleCluster(it) }
    }

    suspend fun archiveCluster(clusterId: Long, reason: String = "Archived") {
        dao.getClusterById(clusterId)?.toDomain()?.let { scheduler.cancelCluster(it) }
        dao.archiveCluster(clusterId, reason)
    }

    suspend fun rearmArchivedCluster(clusterId: Long) {
        dao.rearmCluster(clusterId)
        dao.getClusterById(clusterId)?.toDomain()?.let { scheduler.scheduleCluster(it) }
    }

    suspend fun deleteCluster(clusterId: Long) {
        dao.getClusterById(clusterId)?.toDomain()?.let { scheduler.cancelCluster(it) }
        dao.deleteClustersByIds(listOf(clusterId))
    }

    suspend fun completeClusterWithStatuses(
        clusterId: Long,
        reason: String,
        statusUpdates: List<Pair<Long, AlarmStatus>>
    ) {
        dao.getClusterById(clusterId)?.toDomain()?.let { scheduler.cancelCluster(it) }
        dao.completeClusterWithStatuses(clusterId, reason, statusUpdates)
    }

    suspend fun setEnableOneMinPrecision(enabled: Boolean) = prefsRepo.setEnableOneMinPrecision(enabled)
    suspend fun setShowImUpButton(show: Boolean) = prefsRepo.setShowImUpButton(show)
    suspend fun setMaxBurstAlarms(maxAlarms: Int) = prefsRepo.setMaxBurstAlarms(maxAlarms)
    suspend fun setThemeMode(mode: AppThemeMode) = prefsRepo.setThemeMode(mode)
    suspend fun setTimeFormatMode(mode: TimeFormatMode) = prefsRepo.setTimeFormatMode(mode)
    suspend fun setAlarmSound(uri: String, title: String) = prefsRepo.setAlarmSound(uri, title)
    suspend fun saveDialPosition(startMin: Int, durationMin: Int, intervalMin: Int) =
        prefsRepo.saveDialPosition(startMin, durationMin, intervalMin)
    suspend fun savePresetSlots(slots: List<BurstPreset?>) = prefsRepo.savePresetSlots(slots)
    suspend fun updatePresetSlot(slotIdx: Int, updated: BurstPreset?) =
        prefsRepo.updatePresetSlotAtomically(slotIdx, updated)
}
