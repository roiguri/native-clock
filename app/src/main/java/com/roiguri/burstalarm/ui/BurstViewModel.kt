package com.roiguri.burstalarm.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.roiguri.burstalarm.alarm.BurstAlarmScheduler
import com.roiguri.burstalarm.data.AlarmRepository
import com.roiguri.burstalarm.data.TimerRepository
import com.roiguri.burstalarm.data.local.BurstDatabase
import com.roiguri.burstalarm.data.preferences.UserPreferences
import com.roiguri.burstalarm.data.preferences.UserPreferencesRepository
import com.roiguri.burstalarm.model.AlarmCluster
import com.roiguri.burstalarm.model.BurstPreset
import com.roiguri.burstalarm.model.DialState
import com.roiguri.burstalarm.model.TimeFormatMode
import com.roiguri.burstalarm.model.TimerItem
import com.roiguri.burstalarm.model.TimerPreset
import com.roiguri.burstalarm.model.TimerStatus
import com.roiguri.burstalarm.model.WorkoutConfig
import com.roiguri.burstalarm.model.WorkoutSoundPack
import com.roiguri.burstalarm.timer.ActiveTimerNotifier
import com.roiguri.burstalarm.timer.TimerIntentExtras
import com.roiguri.burstalarm.timer.TimerRingingService
import com.roiguri.burstalarm.timer.TimerScheduler
import com.roiguri.burstalarm.ui.theme.AppThemeMode
import com.roiguri.burstalarm.workout.WorkoutRunState
import com.roiguri.burstalarm.workout.WorkoutSessionService
import com.roiguri.burstalarm.workout.WorkoutSessionStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BurstViewModel(application: Application) : AndroidViewModel(application) {

    private val db = BurstDatabase.getInstance(application)
    private val prefsRepo = UserPreferencesRepository(application)
    private val repository = AlarmRepository(
        dao = db.alarmDao(),
        prefsRepo = prefsRepo,
        scheduler = BurstAlarmScheduler(application)
    )
    private val timerRepository = TimerRepository(dao = db.timerDao())
    private val timerScheduler = TimerScheduler(application)

    val clusters: StateFlow<List<AlarmCluster>> = repository.clustersFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val timers: StateFlow<List<TimerItem>> = timerRepository.timersFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val workoutRunState: StateFlow<WorkoutRunState?> = WorkoutSessionStore.runState

    val prefs: StateFlow<UserPreferences> = repository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    init {
        viewModelScope.launch {
            repository.seedInitialDataIfNeeded()
            ActiveTimerNotifier.sync(getApplication(), timerRepository.getAllTimersOnce())
        }
    }

    fun armNewCluster(
        startMin: Int,
        intervalMin: Int,
        minutes: List<Int>,
        enabledFlags: List<Boolean> = emptyList(),
        label: String = "",
        repeatDays: Set<Int> = emptySet()
    ) {
        viewModelScope.launch {
            repository.insertCluster(startMin, intervalMin, minutes, enabledFlags, label, repeatDays)
            recordRecentPresetInternal(startMin, minutes.size, intervalMin)
        }
    }

    fun replaceClustersWithNew(
        replaceIds: List<Long>,
        startMin: Int,
        intervalMin: Int,
        minutes: List<Int>,
        label: String = "",
        repeatDays: Set<Int> = emptySet()
    ) {
        viewModelScope.launch {
            repository.replaceClusters(replaceIds, startMin, intervalMin, minutes, label, repeatDays)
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

    fun updateClusterLabel(clusterId: Long, label: String) {
        viewModelScope.launch {
            repository.setClusterLabel(clusterId, label)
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
        deleteOtherIds: List<Long> = emptyList(),
        repeatDays: Set<Int>? = null,
        label: String? = null
    ) {
        viewModelScope.launch {
            repository.updateClusterSchedule(
                clusterId = clusterId,
                startTimeMinutes = startMin,
                intervalMinutes = intervalMin,
                minutes = minutes,
                enabledFlags = enabledFlags,
                deleteOtherIds = deleteOtherIds,
                repeatDays = repeatDays,
                label = label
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

    // --- Timers ---

    fun startNewTimer(durationSeconds: Int, label: String = "") {
        val safeSec = durationSeconds.coerceAtLeast(1)
        viewModelScope.launch {
            val trimmed = label.trim()
            val created = timerRepository.startNewTimer(
                durationMs = safeSec * 1000L,
                label = trimmed
            )
            timerScheduler.scheduleTimer(created)
            if (trimmed.isNotEmpty()) {
                prefsRepo.recordTimerLabel(trimmed)
            }
            ActiveTimerNotifier.sync(getApplication(), timerRepository.getAllTimersOnce())
        }
    }

    fun startTimerPreset(preset: TimerPreset) {
        startNewTimer(durationSeconds = preset.durationSeconds, label = preset.label)
    }

    fun pauseTimer(timer: TimerItem) {
        viewModelScope.launch {
            timerScheduler.cancelTimer(timer.id)
            timerRepository.pauseTimer(timer)
            ActiveTimerNotifier.sync(getApplication(), timerRepository.getAllTimersOnce())
        }
    }

    fun resumeTimer(timer: TimerItem) {
        viewModelScope.launch {
            val resumed = timerRepository.resumeTimer(timer)
            timerScheduler.scheduleTimer(resumed)
            ActiveTimerNotifier.sync(getApplication(), timerRepository.getAllTimersOnce())
        }
    }

    fun addOneMinuteToTimer(timer: TimerItem) {
        viewModelScope.launch {
            if (timer.status == TimerStatus.RINGING) {
                val intent = Intent(getApplication(), TimerRingingService::class.java).apply {
                    action = TimerRingingService.ACTION_ADD_ONE_MINUTE
                    putExtra(TimerIntentExtras.EXTRA_TIMER_ID, timer.id)
                }
                runCatching { getApplication<Application>().startService(intent) }
            } else {
                val updated = timerRepository.addOneMinute(timer)
                if (updated.status == TimerStatus.RUNNING) {
                    timerScheduler.scheduleTimer(updated)
                }
                ActiveTimerNotifier.sync(getApplication(), timerRepository.getAllTimersOnce())
            }
        }
    }

    fun updateTimerLabel(timerId: Long, label: String) {
        viewModelScope.launch {
            val trimmed = label.trim()
            timerRepository.updateLabel(timerId, trimmed)
            if (trimmed.isNotEmpty()) {
                prefsRepo.recordTimerLabel(trimmed)
            }
            ActiveTimerNotifier.sync(getApplication(), timerRepository.getAllTimersOnce())
        }
    }

    fun deleteTimer(timer: TimerItem) {
        viewModelScope.launch {
            timerScheduler.cancelTimer(timer.id)
            if (timer.status == TimerStatus.RINGING) {
                val intent = Intent(getApplication(), TimerRingingService::class.java).apply {
                    action = TimerRingingService.ACTION_DISMISS_TIMER
                    putExtra(TimerIntentExtras.EXTRA_TIMER_ID, timer.id)
                }
                runCatching { getApplication<Application>().startService(intent) }
            } else {
                timerRepository.deleteTimer(timer.id)
                ActiveTimerNotifier.sync(getApplication(), timerRepository.getAllTimersOnce())
            }
        }
    }

    fun updateTimerPresetSlot(slotIdx: Int, updated: TimerPreset?) {
        viewModelScope.launch {
            prefsRepo.updateTimerPresetSlotAtomically(slotIdx, updated)
            val label = updated?.label?.trim().orEmpty()
            if (label.isNotEmpty()) {
                prefsRepo.recordTimerLabel(label)
            }
        }
    }

    fun togglePinTimerPresetSlot(slotIdx: Int): Boolean? {
        val target = prefs.value.timerPresetSlots.getOrNull(slotIdx) ?: return null
        val nextPinned = !target.isPinned
        viewModelScope.launch {
            prefsRepo.updateTimerPresetSlotAtomically(slotIdx, target.copy(isPinned = nextPinned))
        }
        return nextPinned
    }

    // --- Workout Interval Timers ---

    fun saveLastWorkoutConfig(config: WorkoutConfig) {
        viewModelScope.launch {
            prefsRepo.saveLastWorkoutConfig(config)
            if (config.setExercises.isNotEmpty()) {
                prefsRepo.recordWorkoutExercises(config.setExercises)
            }
        }
    }

    fun startWorkout(config: WorkoutConfig) {
        viewModelScope.launch {
            prefsRepo.saveLastWorkoutConfig(config)
            if (config.setExercises.isNotEmpty()) {
                prefsRepo.recordWorkoutExercises(config.setExercises)
            }
        }
        WorkoutSessionService.start(getApplication(), config)
    }

    fun pauseWorkout() {
        WorkoutSessionService.sendAction(getApplication(), WorkoutSessionService.ACTION_PAUSE)
    }

    fun resumeWorkout() {
        WorkoutSessionService.sendAction(getApplication(), WorkoutSessionService.ACTION_RESUME)
    }

    fun skipWorkoutPhase() {
        WorkoutSessionService.sendAction(getApplication(), WorkoutSessionService.ACTION_SKIP_PHASE)
    }

    fun restartWorkoutSet() {
        WorkoutSessionService.sendAction(getApplication(), WorkoutSessionService.ACTION_RESTART_SET)
    }

    fun stopWorkout() {
        WorkoutSessionService.sendAction(getApplication(), WorkoutSessionService.ACTION_STOP)
    }

    fun saveWorkoutTemplate(template: WorkoutConfig) {
        viewModelScope.launch {
            val current = prefs.value.workoutTemplates
            val trimmedName = template.name.trim().ifBlank { "Custom" }
            val normalized = template.copy(
                id = template.id.ifBlank { "custom_${System.currentTimeMillis()}" },
                name = trimmedName
            )
            val existingIdx = current.indexOfFirst { it.id == normalized.id }
            val next = if (existingIdx >= 0) {
                current.mapIndexed { i, item -> if (i == existingIdx) normalized else item }
            } else {
                current + normalized
            }
            prefsRepo.saveWorkoutTemplates(next)
            if (normalized.setExercises.isNotEmpty()) {
                prefsRepo.recordWorkoutExercises(normalized.setExercises)
            }
        }
    }

    fun deleteWorkoutTemplate(templateId: String) {
        viewModelScope.launch {
            val next = prefs.value.workoutTemplates.filterNot { it.id == templateId }
            if (next.isNotEmpty()) {
                prefsRepo.saveWorkoutTemplates(next)
            }
        }
    }

    fun setWorkoutSoundPack(pack: WorkoutSoundPack) {
        viewModelScope.launch {
            prefsRepo.setWorkoutSoundPack(pack)
        }
    }

    fun setSpeakWorkoutExercises(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setSpeakWorkoutExercises(enabled)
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
