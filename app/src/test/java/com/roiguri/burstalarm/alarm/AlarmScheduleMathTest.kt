package com.roiguri.burstalarm.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class AlarmScheduleMathTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private fun calUtc(year: Int, month: Int, day: Int, hour: Int, minute: Int, second: Int = 0): Long {
        return Calendar.getInstance(utc).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, second)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun oneShot_laterToday_schedulesToday() {
        // Mon 2026-06-01 06:30:00 UTC -> alarm 07:00
        val now = calUtc(2026, Calendar.JUNE, 1, 6, 30, 0)
        val trigger = BurstAlarmScheduler.computeNextTriggerMillis(
            minuteOfDay = 7 * 60,
            repeatDays = emptySet(),
            nowMillis = now,
            timeZone = utc
        )
        assertEquals(calUtc(2026, Calendar.JUNE, 1, 7, 0, 0), trigger)
    }

    @Test
    fun oneShot_alreadyPassedToday_schedulesTomorrow() {
        // Mon 2026-06-01 07:00:05 UTC -> alarm 07:00 -> Tue 2026-06-02 07:00
        val now = calUtc(2026, Calendar.JUNE, 1, 7, 0, 5)
        val trigger = BurstAlarmScheduler.computeNextTriggerMillis(
            minuteOfDay = 7 * 60,
            repeatDays = emptySet(),
            nowMillis = now,
            timeZone = utc
        )
        assertEquals(calUtc(2026, Calendar.JUNE, 2, 7, 0, 0), trigger)
    }

    @Test
    fun repeating_skipsNonMatchingDays() {
        // Mon 2026-06-01 08:00 UTC, repeat only Wednesday -> Wed 2026-06-03 07:00
        val now = calUtc(2026, Calendar.JUNE, 1, 8, 0, 0)
        val trigger = BurstAlarmScheduler.computeNextTriggerMillis(
            minuteOfDay = 7 * 60,
            repeatDays = setOf(Calendar.WEDNESDAY),
            nowMillis = now,
            timeZone = utc
        )
        assertEquals(calUtc(2026, Calendar.JUNE, 3, 7, 0, 0), trigger)
        assertTrue(trigger > now)
    }

    @Test
    fun repeating_sameDayAlreadyPassed_wrapsToNextWeek() {
        // Mon 2026-06-01 08:00 UTC, repeat only Monday -> Mon 2026-06-08 07:00
        val now = calUtc(2026, Calendar.JUNE, 1, 8, 0, 0)
        val trigger = BurstAlarmScheduler.computeNextTriggerMillis(
            minuteOfDay = 7 * 60,
            repeatDays = setOf(Calendar.MONDAY),
            nowMillis = now,
            timeZone = utc
        )
        assertEquals(calUtc(2026, Calendar.JUNE, 8, 7, 0, 0), trigger)
    }
}
