package com.roiguri.burstalarm.data

import com.roiguri.burstalarm.data.local.TimerDao
import com.roiguri.burstalarm.data.local.TimerEntity
import com.roiguri.burstalarm.model.TimerItem
import com.roiguri.burstalarm.model.TimerMath
import com.roiguri.burstalarm.model.TimerStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TimerRepository(
    private val dao: TimerDao
) {
    val timersFlow: Flow<List<TimerItem>> = dao.observeAllTimers().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun getAllTimersOnce(): List<TimerItem> =
        dao.getAllTimersOnce().map { it.toDomain() }

    suspend fun getTimerById(id: Long): TimerItem? =
        dao.getTimerById(id)?.toDomain()

    suspend fun startNewTimer(
        durationMs: Long,
        label: String = "",
        nowEpochMs: Long = System.currentTimeMillis()
    ): TimerItem {
        val safeDuration = durationMs.coerceAtLeast(1000L)
        val endEpoch = nowEpochMs + safeDuration
        val entity = TimerEntity(
            label = label.trim(),
            initialDurationMs = safeDuration,
            remainingMs = safeDuration,
            endEpochMs = endEpoch,
            status = TimerStatus.RUNNING.name,
            createdAtMs = nowEpochMs
        )
        val id = dao.insertTimer(entity)
        return entity.copy(id = id).toDomain()
    }

    suspend fun pauseTimer(
        timer: TimerItem,
        nowEpochMs: Long = System.currentTimeMillis()
    ): TimerItem {
        val remaining = timer.currentRemainingMs(nowEpochMs).coerceAtLeast(1000L)
        dao.updateTimerState(
            id = timer.id,
            initialDurationMs = timer.initialDurationMs,
            remainingMs = remaining,
            endEpochMs = 0L,
            status = TimerStatus.PAUSED.name
        )
        return timer.copy(
            remainingMs = remaining,
            endEpochMs = 0L,
            status = TimerStatus.PAUSED
        )
    }

    suspend fun resumeTimer(
        timer: TimerItem,
        nowEpochMs: Long = System.currentTimeMillis()
    ): TimerItem {
        val remaining = timer.remainingMs.coerceAtLeast(1000L)
        val endEpoch = nowEpochMs + remaining
        dao.updateTimerState(
            id = timer.id,
            initialDurationMs = timer.initialDurationMs,
            remainingMs = remaining,
            endEpochMs = endEpoch,
            status = TimerStatus.RUNNING.name
        )
        return timer.copy(
            remainingMs = remaining,
            endEpochMs = endEpoch,
            status = TimerStatus.RUNNING
        )
    }

    suspend fun addOneMinute(
        timer: TimerItem,
        nowEpochMs: Long = System.currentTimeMillis()
    ): TimerItem {
        val baseRemaining = timer.currentRemainingMs(nowEpochMs)
        val newRemaining = baseRemaining + TimerMath.ONE_MINUTE_MS
        val newInitial = maxOf(timer.initialDurationMs, newRemaining)
        val nextStatus = if (timer.status == TimerStatus.PAUSED) {
            TimerStatus.PAUSED
        } else {
            TimerStatus.RUNNING
        }
        val newEnd = if (nextStatus == TimerStatus.RUNNING) nowEpochMs + newRemaining else 0L
        dao.updateTimerState(
            id = timer.id,
            initialDurationMs = newInitial,
            remainingMs = newRemaining,
            endEpochMs = newEnd,
            status = nextStatus.name
        )
        return timer.copy(
            initialDurationMs = newInitial,
            remainingMs = newRemaining,
            endEpochMs = newEnd,
            status = nextStatus
        )
    }

    suspend fun markRinging(id: Long) {
        val current = dao.getTimerById(id) ?: return
        dao.updateTimerState(
            id = id,
            initialDurationMs = current.initialDurationMs,
            remainingMs = 0L,
            endEpochMs = 0L,
            status = TimerStatus.RINGING.name
        )
    }

    suspend fun updateLabel(id: Long, label: String) {
        dao.updateTimerLabel(id, label.trim())
    }

    suspend fun deleteTimer(id: Long) {
        dao.deleteTimer(id)
    }
}
