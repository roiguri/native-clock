package com.roiguri.burstalarm.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TimerDao {

    @Query("SELECT * FROM timers ORDER BY createdAtMs ASC")
    fun observeAllTimers(): Flow<List<TimerEntity>>

    @Query("SELECT * FROM timers ORDER BY createdAtMs ASC")
    suspend fun getAllTimersOnce(): List<TimerEntity>

    @Query("SELECT * FROM timers WHERE id = :id LIMIT 1")
    suspend fun getTimerById(id: Long): TimerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimer(timer: TimerEntity): Long

    @Query(
        """
        UPDATE timers
        SET remainingMs = :remainingMs,
            endEpochMs = :endEpochMs,
            status = :status,
            initialDurationMs = :initialDurationMs
        WHERE id = :id
        """
    )
    suspend fun updateTimerState(
        id: Long,
        initialDurationMs: Long,
        remainingMs: Long,
        endEpochMs: Long,
        status: String
    )

    @Query("UPDATE timers SET label = :label WHERE id = :id")
    suspend fun updateTimerLabel(id: Long, label: String)

    @Query("DELETE FROM timers WHERE id = :id")
    suspend fun deleteTimer(id: Long)
}
