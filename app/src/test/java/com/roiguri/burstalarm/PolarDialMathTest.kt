package com.roiguri.burstalarm

import com.roiguri.burstalarm.ui.alarms.PolarDialMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class PolarDialMathTest {

    @Test
    fun cardinalAnglesMapToExpected24hTimes() {
        assertEquals(0, PolarDialMath.snapTo5Min(PolarDialMath.radiansToMinutes(-PI / 2.0)))
        assertEquals(360, PolarDialMath.snapTo5Min(PolarDialMath.radiansToMinutes(0.0)))
        assertEquals(720, PolarDialMath.snapTo5Min(PolarDialMath.radiansToMinutes(PI / 2.0)))
        assertEquals(1080, PolarDialMath.snapTo5Min(PolarDialMath.radiansToMinutes(PI)))
    }

    @Test
    fun formatTime24hHandlesMidnightWrap() {
        assertEquals("00:00", PolarDialMath.formatTime24h(0))
        assertEquals("00:00", PolarDialMath.formatTime24h(1440))
        assertEquals("23:55", PolarDialMath.formatTime24h(-5))
        assertEquals("07:03", PolarDialMath.formatTime24h(423))
    }

    @Test
    fun clusterAlarmsWrapCleanlyAcrossMidnight() {
        val alarms = PolarDialMath.computeClusterAlarms(
            startMin = 23 * 60 + 50,
            durationMin = 20,
            intervalMin = 5
        )
        assertEquals(
            listOf("23:50", "23:55", "00:00", "00:05", "00:10"),
            alarms.map { PolarDialMath.formatTime24h(it) }
        )
    }

    @Test
    fun snap5MinVs1MinDistinction() {
        assertEquals(425, PolarDialMath.snapTo5Min(423.2))
        assertEquals(423, PolarDialMath.snapTo1Min(423.2))
    }

    @Test
    fun shortestAngleDeltaHandlesWrapAround() {
        val delta = PolarDialMath.shortestAngleDelta(PI - 0.1, -PI + 0.1)
        assertEquals(0.2, delta, 1e-6)
    }

    @Test
    fun burstsOverlapDetectsWindowAndMidnightCollisions() {
        val a = PolarDialMath.computeClusterAlarms(420, 20, 5) // 07:00..07:20
        val bDisjoint = PolarDialMath.computeClusterAlarms(450, 15, 5) // 07:30..07:45
        val bPartial = PolarDialMath.computeClusterAlarms(430, 20, 5) // 07:10..07:30
        val bInterleaved = PolarDialMath.computeClusterAlarms(423, 9, 3) // 07:03..07:12

        assertFalse(PolarDialMath.burstsOverlap(a, bDisjoint))
        assertTrue(PolarDialMath.burstsOverlap(a, bPartial))
        assertTrue(PolarDialMath.burstsOverlap(a, bInterleaved))

        val lateNight = PolarDialMath.computeClusterAlarms(23 * 60 + 55, 15, 5) // 23:55..00:10
        val afterMidnight = PolarDialMath.computeClusterAlarms(5, 15, 5) // 00:05..00:20
        assertTrue(PolarDialMath.burstsOverlap(lateNight, afterMidnight))
        assertEquals(setOf(5, 10), PolarDialMath.collidingMinutes(lateNight.toSet(), afterMidnight))
    }

    @Test
    fun dateAndWeekdayRepeatCalculations() {
        // Today vs Tomorrow
        assertEquals("Today", PolarDialMath.nextOccurrenceDayLabel(minuteOfDay = 500, nowMinuteOfDay = 400))
        assertEquals("Tomorrow", PolarDialMath.nextOccurrenceDayLabel(minuteOfDay = 400, nowMinuteOfDay = 400))
        assertEquals("Tomorrow", PolarDialMath.nextOccurrenceDayLabel(minuteOfDay = 300, nowMinuteOfDay = 400))

        // Recurring weekday countdown: Saturday(7) 21:00 -> Monday(2) 07:00 = 1d 10h = 2040m
        val delta = PolarDialMath.minutesUntilNextOccurrence(
            minuteOfDay = 420,
            repeatDays = setOf(2, 3, 4, 5, 6), // Mon..Fri
            nowDayOfWeek = 7, // Sat
            nowMinuteOfDay = 21 * 60
        )
        assertEquals(2040, delta)
        assertEquals(
            "Mon 07:00 · in 1d 10h",
            PolarDialMath.formatNextAlarmSummary(420, delta, nowDayOfWeek = 7, nowMinuteOfDay = 21 * 60)
        )

        // Repeat summaries
        assertEquals("Weekdays", PolarDialMath.formatRepeatSummary(setOf(2, 3, 4, 5, 6), 420, 400))
        assertEquals("Weekends", PolarDialMath.formatRepeatSummary(setOf(1, 7), 420, 400))
        assertEquals("Mon, Wed, Fri", PolarDialMath.formatRepeatSummary(setOf(2, 4, 6), 420, 400))
        assertFalse(PolarDialMath.repeatDaysCanCollide(setOf(2, 3, 4, 5, 6), setOf(1, 7)))
        assertTrue(PolarDialMath.repeatDaysCanCollide(emptySet(), setOf(1, 7)))
    }
}
