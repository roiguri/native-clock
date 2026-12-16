package com.roiguri.burstalarm.model

enum class TimeFormatMode(val label: String) {
    SYSTEM("System"),
    H12("12h"),
    H24("24h");

    companion object {
        fun fromStored(value: String?): TimeFormatMode =
            entries.find { it.name == value } ?: SYSTEM
    }
}

enum class AlarmStatus {
    PENDING,
    RINGING,
    DISMISSED,
    SNOOZED,
    AUTO_CANCELLED
}

data class AlarmInstance(
    val id: Long,
    val minuteOfDay: Int,
    val isEnabled: Boolean = true,
    val status: AlarmStatus = AlarmStatus.PENDING
)

data class AlarmCluster(
    val id: Long,
    val startTimeMinutes: Int,
    val intervalMinutes: Int,
    val isEnabled: Boolean = true,
    val autoCancelRemaining: Boolean = false,
    val repeatDays: Set<Int> = emptySet(), // Calendar.SUNDAY(1)..Calendar.SATURDAY(7); empty = one-shot
    val isArchived: Boolean = false,
    val archiveReason: String? = null,
    val label: String = "",
    val instances: List<AlarmInstance>,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val firstMinute: Int get() = instances.firstOrNull()?.minuteOfDay ?: startTimeMinutes
    val lastMinute: Int get() = instances.lastOrNull()?.minuteOfDay ?: startTimeMinutes
    val isBurst: Boolean get() = instances.size > 1
    val enabledCount: Int get() = instances.count { it.isEnabled }
}

/**
 * Auto-populated from recent armed bursts, with support for pinning favorites.
 */
data class BurstPreset(
    val startTimeMinutes: Int,
    val count: Int,
    val intervalMinutes: Int,
    val isPinned: Boolean = false,
    val label: String = ""
) {
    val key: String get() = "$startTimeMinutes:$count:$intervalMinutes"
}

enum class DialGestureMode {
    IDLE,
    RING_5M,
    BURST_SWEEP
}

data class DialState(
    val startMin: Int = 420,      // 07:00
    val durationMin: Int = 20,    // 07:00 -> 07:20 (5 alarms @ 5m)
    val intervalMin: Int = 5,
    val label: String = "",
    val repeatDays: Set<Int> = emptySet(),
    val gesture: DialGestureMode = DialGestureMode.IDLE
)
