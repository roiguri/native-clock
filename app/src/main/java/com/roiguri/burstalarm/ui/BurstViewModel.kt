package com.roiguri.burstalarm.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.roiguri.burstalarm.alarm.BurstAlarmScheduler
import com.roiguri.burstalarm.data.AlarmRepository
import com.roiguri.burstalarm.data.local.BurstDatabase
import com.roiguri.burstalarm.data.preferences.UserPreferences
import com.roiguri.burstalarm.data.preferences.UserPreferencesRepository
import com.roiguri.burstalarm.model.AlarmCluster
import com.roiguri.burstalarm.model.BurstPreset
import com.roiguri.burstalarm.model.DialState
import com.roiguri.burstalarm.model.TimeFormatMode
import com.roiguri.burstalarm.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BurstViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AlarmRepository(
        dao = BurstDatabase.getInstance(application).alarmDao(),
        prefsRepo = UserPreferencesRepository(application),
        scheduler = BurstAlarmScheduler(application)
    )

    val clusters: StateFlow<List<AlarmCluster>> = repository.clustersFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val prefs: StateFlow<UserPreferences> = repository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    init {
        viewModelScope.launch {
            repository.seedInitialDataIfNeeded()
        }
    }

    fun armNewCluster(
        startMin: Int,
        intervalMin: Int,
        minutes: List<Int>,
        enabledFlags: List<Boolean> = emptyList(),
        label: String = ""
    ) {
        viewModelScope.launch {
            repository.insertCluster(startMin, intervalMin, minutes, enabledFlags, label)
            recordRecentPresetInternal(startMin, minutes.size, intervalMin)
        }
    }

    fun replaceClustersWithNew(
        replaceIds: List<Long>,
        startMin: Int,
        intervalMin: Int,
        minutes: List<Int>,
        label: String = ""
    ) {
        viewModelScope.launch {
            repository.replaceClusters(replaceIds, startMin, intervalMin, minutes, label)
            recordRecentPresetInternal(startMin, minutes.size, intervalMin)
        }
    }

    fun reenableCluster(cluster: AlarmCluster) {
        viewModelScope.launch {
            repository.reenableCluster(cluster.id)
            recordRecentPresetInternal(cluster.startTimeMinutes, cluster.instances.size, cluster.intervalMinutes)
        }
    }

    fun toggleCluster(cluster: AlarmCluster) {
        viewModelScope.launch {
            repository.setClusterEnabled(cluster.id, !cluster.isEnabled)
        }
    }

    fun toggleInstance(clusterId: Long, instanceId: Long, currentEnabled: Boolean) {
        viewModelScope.launch {
            repository.setInstanceEnabled(clusterId, instanceId, !currentEnabled)
        }
    }

    fun toggleRepeatDay(cluster: AlarmCluster, calDay: Int) {
        val nextDays = if (calDay in cluster.repeatDays) {
            cluster.repeatDays - calDay
        } else {
            cluster.repeatDays + calDay
        }
        viewModelScope.launch {
            repository.setRepeatDays(cluster.id, nextDays)
        }
    }

    fun toggleCascade(cluster: AlarmCluster) {
        viewModelScope.launch {
            repository.setAutoCancel(cluster.id, !cluster.autoCancelRemaining)
        }
    }

    fun updateClusterTime(cluster: AlarmCluster, newStartMin: Int) {
        viewModelScope.launch {
            repository.updateClusterTime(cluster, newStartMin)
        }
    }

    fun updateClusterSchedule(
        clusterId: Long,
        startMin: Int,
        intervalMin: Int,
        minutes: List<Int>,
        enabledFlags: List<Boolean> = emptyList(),
        deleteOtherIds: List<Long> = emptyList()
    ) {
        viewModelScope.launch {
            repository.updateClusterSchedule(
                clusterId = clusterId,
                startTimeMinutes = startMin,
                intervalMinutes = intervalMin,
                minutes = minutes,
                enabledFlags = enabledFlags,
                deleteOtherIds = deleteOtherIds
            )
            recordRecentPresetInternal(startMin, minutes.size, intervalMin)
        }
    }

    fun archiveCluster(clusterId: Long, reason: String = "Archived") {
        viewModelScope.launch {
            repository.archiveCluster(clusterId, reason)
        }
    }

    fun rearmArchivedCluster(clusterId: Long) {
        viewModelScope.launch {
            repository.rearmArchivedCluster(clusterId)
        }
    }

    fun deleteCluster(clusterId: Long) {
        viewModelScope.launch {
            repository.deleteCluster(clusterId)
        }
    }

    fun updatePresetSlot(slotIdx: Int, updated: BurstPreset?) {
        viewModelScope.launch {
            repository.updatePresetSlot(slotIdx, updated)
        }
    }

    fun togglePinPresetSlot(slotIdx: Int): Boolean? {
        val current = prefs.value.presetSlots
        val target = current.getOrNull(slotIdx) ?: return null
        val nextPinned = !target.isPinned
        val next = current.mapIndexed { idx, item ->
            if (idx == slotIdx) item?.copy(isPinned = nextPinned) else item
        }
        viewModelScope.launch {
            repository.savePresetSlots(next)
        }
        return nextPinned
    }

    fun setEnableOneMinPrecision(enabled: Boolean) {
        viewModelScope.launch {
            repository.setEnableOneMinPrecision(enabled)
        }
    }

    fun setShowImUpButton(show: Boolean) {
        viewModelScope.launch {
            repository.setShowImUpButton(show)
        }
    }

    fun setMaxBurstAlarms(maxAlarms: Int) {
        viewModelScope.launch {
            repository.setMaxBurstAlarms(maxAlarms)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun setTimeFormatMode(mode: TimeFormatMode) {
        viewModelScope.launch {
            repository.setTimeFormatMode(mode)
        }
    }

    fun setAlarmSound(uri: String, title: String) {
        viewModelScope.launch {
            repository.setAlarmSound(uri, title)
        }
    }

    fun saveDialPosition(state: DialState) {
        viewModelScope.launch {
            repository.saveDialPosition(state.startMin, state.durationMin, state.intervalMin)
        }
    }

    private suspend fun recordRecentPresetInternal(startMin: Int, count: Int, intervalMin: Int) {
        val current = prefs.value.presetSlots
        val incoming = BurstPreset(startMin, count, intervalMin, isPinned = false)
        if (current.any { it?.key == incoming.key }) return
        val mutable = current.toMutableList()
        val emptyIdx = mutable.indexOfFirst { it == null }
        if (emptyIdx != -1) {
            mutable[emptyIdx] = incoming
            repository.savePresetSlots(mutable)
            return
        }
        val unpinnedIdx = mutable.indexOfLast { it != null && !it.isPinned }
        if (unpinnedIdx != -1) {
            mutable[unpinnedIdx] = incoming
            repository.savePresetSlots(mutable)
        }
    }
}
