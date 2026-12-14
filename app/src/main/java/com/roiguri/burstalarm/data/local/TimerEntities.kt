package com.roiguri.burstalarm.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.roiguri.burstalarm.model.TimerItem
import com.roiguri.burstalarm.model.TimerStatus

@Entity(tableName = "timers")
data class TimerEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val label: String = "",
    val initialDurationMs: Long,
    val remainingMs: Long,
    val endEpochMs: Long,
    val status: String,
    val createdAtMs: Long
) {
    fun toDomain(): TimerItem = TimerItem(
        id = id,
        label = label,
        initialDurationMs = initialDurationMs,
        remainingMs = remainingMs,
        endEpochMs = endEpochMs,
        status = TimerStatus.fromStored(status),
        createdAtMs = createdAtMs
    )
}
