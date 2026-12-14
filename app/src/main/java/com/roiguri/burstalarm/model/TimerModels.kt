package com.roiguri.burstalarm.model

import androidx.compose.runtime.Immutable

enum class TimerStatus {
    RUNNING,
    PAUSED,
    RINGING;

    companion object {
        fun fromStored(value: String?): TimerStatus =
            entries.find { it.name == value } ?: PAUSED
    }
}

@Immutable
data class TimerItem(
    val id: Long,
    val label: String = "",
    val initialDurationMs: Long,
    val remainingMs: Long,
    val endEpochMs: Long,
    val status: TimerStatus,
    val createdAtMs: Long = 0L
) {
    fun currentRemainingMs(nowEpochMs: Long = System.currentTimeMillis()): Long = when (status) {
        TimerStatus.RUNNING -> (endEpochMs - nowEpochMs).coerceAtLeast(0L)
        TimerStatus.PAUSED -> remainingMs.coerceAtLeast(0L)
        TimerStatus.RINGING -> 0L
    }

    fun progressFraction(nowEpochMs: Long = System.currentTimeMillis()): Float {
        val denom = initialDurationMs.coerceAtLeast(1000L).toFloat()
        return (currentRemainingMs(nowEpochMs).toFloat() / denom).coerceIn(0f, 1f)
    }
}

@Immutable
data class TimerPreset(
    val durationSeconds: Int,
    val label: String = "",
    val isPinned: Boolean = false
)

/**
 * Pure-Kotlin timer math, keypad input parsing, duration formatting, and tag autocomplete helpers.
 */
object TimerMath {
    const val MAX_DIGITS = 6
    const val ONE_MINUTE_MS = 60_000L
    const val MAX_DURATION_SECONDS = 99 * 3600 + 59 * 60 + 59

    fun appendDigit(rawDigits: String, input: String): String {
        val cleanCurrent = rawDigits.filter { it.isDigit() }.takeLast(MAX_DIGITS)
        val cleanInput = input.filter { it.isDigit() }
        if (cleanInput.isEmpty()) return cleanCurrent
        val combined = (cleanCurrent + cleanInput).trimStart('0')
        return if (combined.length > MAX_DIGITS) cleanCurrent else combined
    }

    fun backspace(rawDigits: String): String {
        val clean = rawDigits.filter { it.isDigit() }
        return if (clean.isEmpty()) "" else clean.dropLast(1)
    }

    fun digitsToDisplayTriple(rawDigits: String): Triple<String, String, String> {
        val padded = rawDigits.filter { it.isDigit() }.takeLast(MAX_DIGITS).padStart(MAX_DIGITS, '0')
        return Triple(
            padded.substring(0, 2),
            padded.substring(2, 4),
            padded.substring(4, 6)
        )
    }

    fun digitsToSeconds(rawDigits: String): Int {
        val (h, m, s) = digitsToDisplayTriple(rawDigits)
        val total = h.toInt() * 3600 + m.toInt() * 60 + s.toInt()
        return total.coerceIn(0, MAX_DURATION_SECONDS)
    }

    fun secondsToDigits(durationSeconds: Int): String {
        val clamped = durationSeconds.coerceIn(0, MAX_DURATION_SECONDS)
        val h = clamped / 3600
        val m = (clamped % 3600) / 60
        val s = clamped % 60
        val formatted = "%02d%02d%02d".format(h, m, s).trimStart('0')
        return formatted
    }

    fun formatCountdown(remainingMs: Long): String {
        val clampedMs = remainingMs.coerceAtLeast(0L)
        val totalSeconds = if (clampedMs == 0L) 0L else (clampedMs + 999L) / 1000L
        val h = totalSeconds / 3600L
        val m = (totalSeconds % 3600L) / 60L
        val s = totalSeconds % 60L
        return if (h > 0L) {
            "%d:%02d:%02d".format(h, m, s)
        } else {
            "%02d:%02d".format(m, s)
        }
    }

    fun formatPresetDuration(durationSeconds: Int): String {
        val clamped = durationSeconds.coerceAtLeast(1)
        val h = clamped / 3600
        val m = (clamped % 3600) / 60
        val s = clamped % 60
        return buildString {
            if (h > 0) append("${h}h")
            if (m > 0) {
                if (isNotEmpty()) append(" ")
                append("${m}m")
            }
            if (s > 0 || isEmpty()) {
                if (isNotEmpty()) append(" ")
                append("${s}s")
            }
        }
    }

    fun recordRecentTag(
        existing: List<String>,
        newTag: String,
        maxCount: Int = 16
    ): List<String> {
        val trimmed = newTag.trim()
        if (trimmed.isEmpty()) return existing
        val filtered = existing.filterNot { it.equals(trimmed, ignoreCase = true) }
        return (listOf(trimmed) + filtered).take(maxCount)
    }

    fun filterTagSuggestions(
        query: String,
        recentTags: List<String>,
        maxCount: Int = 8
    ): List<String> {
        val q = query.trim()
        if (q.isEmpty()) return recentTags.take(maxCount)
        val prefix = recentTags.filter { it.startsWith(q, ignoreCase = true) }
        val contains = recentTags.filter {
            !it.startsWith(q, ignoreCase = true) && it.contains(q, ignoreCase = true)
        }
        return (prefix + contains).take(maxCount)
    }
}
