package com.roiguri.burstalarm.ui.alarms

import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Pure polar geometry and strict 24-hour time math for the Burst Polar Dial.
 * 00:00 sits at 12 o'clock (-PI/2), 06:00 at 3 o'clock (0), 12:00 at 6 o'clock (+PI/2), 18:00 at 9 o'clock (PI).
 */
object PolarDialMath {
    const val MINUTES_PER_DAY = 1440
    const val MAX_BURST_DURATION_MIN = 180
    const val MAX_BURST_STEPS = 24

    fun mod1440(minutes: Int): Int {
        val m = minutes % MINUTES_PER_DAY
        return if (m < 0) m + MINUTES_PER_DAY else m
    }

    fun formatTime24h(totalMinutes: Int): String {
        val m = mod1440(totalMinutes)
        val hh = m / 60
        val mm = m % 60
        return "%02d:%02d".format(hh, mm)
    }

    fun formatTime(totalMinutes: Int, is24Hour: Boolean = true): String {
        if (is24Hour) return formatTime24h(totalMinutes)
        val m = mod1440(totalMinutes)
        val hh = m / 60
        val mm = m % 60
        val h12 = if (hh % 12 == 0) 12 else hh % 12
        val suffix = if (hh < 12) "AM" else "PM"
        return "%d:%02d %s".format(h12, mm, suffix)
    }

    fun formatTimeShort(totalMinutes: Int, is24Hour: Boolean = true): String {
        if (is24Hour) return formatTime24h(totalMinutes)
        val m = mod1440(totalMinutes)
        val hh = m / 60
        val mm = m % 60
        val h12 = if (hh % 12 == 0) 12 else hh % 12
        return "%d:%02d".format(h12, mm)
    }

    fun periodLabel(totalMinutes: Int): String {
        val h = mod1440(totalMinutes) / 60
        return when (h) {
            in 6..11 -> "Morning"
            in 12..18 -> "Afternoon"
            in 19..20 -> "Evening"
            else -> "Night"
        }
    }

    /**
     * Converts minutes since 00:00 [0..1439] into radians where -PI/2 is top (00:00).
     */
    fun minutesToRadians(minutes: Int): Double {
        return (mod1440(minutes).toDouble() / MINUTES_PER_DAY) * (2.0 * PI) - (PI / 2.0)
    }

    /**
     * Converts minutes since 00:00 [0..1439] into Canvas sweep degrees where -90f is top (00:00).
     */
    fun minutesToDegrees(minutes: Int): Float {
        return (mod1440(minutes).toFloat() / MINUTES_PER_DAY) * 360f - 90f
    }

    /**
     * Converts a polar angle (radians from atan2) into fractional minutes [0.0, 1440.0).
     */
    fun radiansToMinutes(radians: Double): Double {
        var a = radians + (PI / 2.0)
        val twoPi = 2.0 * PI
        while (a < 0.0) a += twoPi
        while (a >= twoPi) a -= twoPi
        return (a / twoPi) * MINUTES_PER_DAY
    }

    fun snapTo5Min(rawMinutes: Double): Int {
        return mod1440(((rawMinutes / 5.0).roundToInt()) * 5)
    }

    fun snapTo1Min(rawMinutes: Double): Int {
        return mod1440(rawMinutes.roundToInt())
    }

    /**
     * Shortest signed angular delta from [fromRad] to [toRad] in (-PI, PI].
     */
    fun shortestAngleDelta(fromRad: Double, toRad: Double): Double {
        var d = toRad - fromRad
        val twoPi = 2.0 * PI
        while (d > PI) d -= twoPi
        while (d < -PI) d += twoPi
        return d
    }

    fun sweptDurationMinutes(cumulativeRadians: Double, intervalMinutes: Int): Int {
        if (cumulativeRadians <= 0.0 || intervalMinutes <= 0) return 0
        val swept = (cumulativeRadians / (2.0 * PI)) * MINUTES_PER_DAY
        val clamped = swept.coerceIn(0.0, MAX_BURST_DURATION_MIN.toDouble())
        return floor(clamped / intervalMinutes).toInt() * intervalMinutes
    }

    fun computeClusterAlarms(startMin: Int, durationMin: Int, intervalMin: Int): List<Int> {
        val safeInterval = intervalMin.coerceAtLeast(1)
        val steps = (durationMin / safeInterval).coerceIn(0, MAX_BURST_STEPS)
        return List(steps + 1) { idx -> mod1440(startMin + idx * safeInterval) }
    }

    /**
     * Returns true if two bursts overlap either by sharing an exact alarm minute
     * or by having overlapping cyclic `start..end` time windows (midnight wrap-safe).
     */
    fun burstsOverlap(aMinutes: List<Int>, bMinutes: List<Int>): Boolean {
        if (aMinutes.isEmpty() || bMinutes.isEmpty()) return false
        val aSet = aMinutes.map { mod1440(it) }.toSet()
        val bSet = bMinutes.map { mod1440(it) }.toSet()
        if (aSet.any { it in bSet }) return true

        val aStart = mod1440(aMinutes.first())
        val aDur = mod1440(aMinutes.last() - aStart)
        val bStart = mod1440(bMinutes.first())
        val bDur = mod1440(bMinutes.last() - bStart)

        val bStartInA = mod1440(bStart - aStart) <= aDur
        val aStartInB = mod1440(aStart - bStart) <= bDur
        return bStartInA || aStartInB
    }

    /**
     * Returns the exact minutes in [incomingMinutes] that collide with [existingEnabledMinutes].
     */
    fun collidingMinutes(existingEnabledMinutes: Set<Int>, incomingMinutes: List<Int>): Set<Int> {
        val normExisting = existingEnabledMinutes.map { mod1440(it) }.toSet()
        return incomingMinutes.map { mod1440(it) }.filter { it in normExisting }.toSet()
    }

    /**
     * Returns "Today" if [minuteOfDay] is still ahead of [nowMinuteOfDay], else "Tomorrow".
     */
    fun nextOccurrenceDayLabel(minuteOfDay: Int, nowMinuteOfDay: Int): String {
        return if (mod1440(minuteOfDay) > mod1440(nowMinuteOfDay)) "Today" else "Tomorrow"
    }

    /**
     * Computes minutes until the next firing of [minuteOfDay] given optional [repeatDays]
     * (using Calendar.SUNDAY=1 .. Calendar.SATURDAY=7). Empty [repeatDays] means one-shot.
     */
    fun minutesUntilNextOccurrence(
        minuteOfDay: Int,
        repeatDays: Set<Int>,
        nowDayOfWeek: Int,
        nowMinuteOfDay: Int
    ): Int {
        val target = mod1440(minuteOfDay)
        val now = mod1440(nowMinuteOfDay)
        if (repeatDays.isEmpty()) {
            val delta = target - now
            return if (delta > 0) delta else delta + MINUTES_PER_DAY
        }
        for (dayOffset in 0..7) {
            val candidateDay = ((nowDayOfWeek - 1 + dayOffset) % 7) + 1
            if (candidateDay in repeatDays) {
                if (dayOffset > 0 || target > now) {
                    return dayOffset * MINUTES_PER_DAY + (target - now)
                }
            }
        }
        return MINUTES_PER_DAY
    }

    /**
     * Formats the top status pill countdown:
     * - Within 24h: "07:00 · in 4h 12m"
     * - Beyond 24h (recurring weekday): "Mon 07:00 · in 2d 4h"
     */
    fun formatNextAlarmSummary(
        targetMinuteOfDay: Int,
        deltaMinutes: Int,
        nowDayOfWeek: Int,
        nowMinuteOfDay: Int,
        is24Hour: Boolean = true
    ): String {
        val timeStr = formatTime(targetMinuteOfDay, is24Hour)
        val safeDelta = deltaMinutes.coerceAtLeast(1)
        val days = safeDelta / MINUTES_PER_DAY
        val remAfterDays = safeDelta % MINUTES_PER_DAY
        val hours = remAfterDays / 60
        val mins = remAfterDays % 60

        return if (days >= 1) {
            val targetTotalMin = mod1440(nowMinuteOfDay) + safeDelta
            val dayShift = targetTotalMin / MINUTES_PER_DAY
            val targetDayOfWeek = ((nowDayOfWeek - 1 + dayShift) % 7) + 1
            val dayName = shortDayName(targetDayOfWeek)
            val durationStr = if (hours > 0) "${days}d ${hours}h" else "${days}d"
            "$dayName $timeStr · in $durationStr"
        } else {
            val durationStr = when {
                hours > 0 && mins > 0 -> "${hours}h ${mins}m"
                hours > 0 -> "${hours}h"
                else -> "${mins}m"
            }
            "$timeStr · in $durationStr"
        }
    }

    /**
     * Formats a cluster's schedule summary ("Today", "Tomorrow", "Every day", "Weekdays", "Weekends", or "Mon, Wed, Fri").
     */
    fun formatRepeatSummary(repeatDays: Set<Int>, firstMinute: Int, nowMinuteOfDay: Int): String {
        if (repeatDays.isEmpty()) return nextOccurrenceDayLabel(firstMinute, nowMinuteOfDay)
        val weekdays = setOf(2, 3, 4, 5, 6) // Mon..Fri
        val weekends = setOf(7, 1)          // Sat..Sun
        return when {
            repeatDays.size == 7 -> "Every day"
            repeatDays == weekdays -> "Weekdays"
            repeatDays == weekends -> "Weekends"
            else -> {
                val ordered = listOf(2, 3, 4, 5, 6, 7, 1)
                ordered.filter { it in repeatDays }.joinToString(", ") { shortDayName(it) }
            }
        }
    }

    fun shortDayName(calendarDayOfWeek: Int): String = when (calendarDayOfWeek) {
        1 -> "Sun"
        2 -> "Mon"
        3 -> "Tue"
        4 -> "Wed"
        5 -> "Thu"
        6 -> "Fri"
        7 -> "Sat"
        else -> ""
    }

    fun repeatDaysCanCollide(aRepeatDays: Set<Int>, bRepeatDays: Set<Int>): Boolean {
        if (aRepeatDays.isEmpty() || bRepeatDays.isEmpty()) return true
        return aRepeatDays.any { it in bRepeatDays }
    }
}
