package com.roiguri.burstalarm.model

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
    val autoCancelRemaining: Boolean = true,
    val isArchived: Boolean = false,
    val archiveReason: String? = null,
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
    val isPinned: Boolean = false
) {
    val key: String get() = "$startTimeMinutes:$count:$intervalMinutes"
}

enum class DialGestureMode {
    IDLE,
    TAP_CANDIDATE,
    TANGENTIAL_SWEEP,
    OUTER_5M,
    OUTER_1M,
    VERNIER_SWEEP
}

data class DialState(
    val startMin: Int = 420,      // 07:00
    val durationMin: Int = 20,    // 07:00 -> 07:20 (5 alarms @ 5m)
    val intervalMin: Int = 5,
    val gesture: DialGestureMode = DialGestureMode.IDLE
)
