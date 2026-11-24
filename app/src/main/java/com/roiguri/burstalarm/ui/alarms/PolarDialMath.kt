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
}
