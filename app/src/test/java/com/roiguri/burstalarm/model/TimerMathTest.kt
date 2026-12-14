package com.roiguri.burstalarm.model

import com.roiguri.burstalarm.data.preferences.RecentTimerLabelsCodec
import com.roiguri.burstalarm.data.preferences.TimerPresetSlotsCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimerMathTest {

    @Test
    fun appendDigit_and_backspace_behave_like_hhmmss_keypad() {
        var digits = ""
        digits = TimerMath.appendDigit(digits, "5")
        assertEquals("5", digits)
        assertEquals(Triple("00", "00", "05"), TimerMath.digitsToDisplayTriple(digits))
        assertEquals(5, TimerMath.digitsToSeconds(digits))

        digits = TimerMath.appendDigit(digits, "00")
        assertEquals("500", digits)
        assertEquals(Triple("00", "05", "00"), TimerMath.digitsToDisplayTriple(digits))
        assertEquals(300, TimerMath.digitsToSeconds(digits))

        digits = TimerMath.backspace(digits)
        assertEquals("50", digits)
        assertEquals(50, TimerMath.digitsToSeconds(digits))
    }

    @Test
    fun formatCountdown_uses_ceiling_seconds_and_hours_when_needed() {
        assertEquals("00:00", TimerMath.formatCountdown(0L))
        assertEquals("00:01", TimerMath.formatCountdown(1L))
        assertEquals("00:01", TimerMath.formatCountdown(1000L))
        assertEquals("04:32", TimerMath.formatCountdown(272_000L))
        assertEquals("1:05:00", TimerMath.formatCountdown(3_900_000L))
    }

    @Test
    fun formatPresetDuration_formats_compactly() {
        assertEquals("45s", TimerMath.formatPresetDuration(45))
        assertEquals("1m", TimerMath.formatPresetDuration(60))
        assertEquals("5m", TimerMath.formatPresetDuration(300))
        assertEquals("1h 30m", TimerMath.formatPresetDuration(5400))
    }

    @Test
    fun tag_autocomplete_prioritizes_prefix_and_deduplicates_lru() {
        var tags = emptyList<String>()
        tags = TimerMath.recordRecentTag(tags, "Pasta")
        tags = TimerMath.recordRecentTag(tags, "Tea")
        tags = TimerMath.recordRecentTag(tags, "Green Tea")
        tags = TimerMath.recordRecentTag(tags, "pasta") // moves to front case-insensitively
        assertEquals(listOf("pasta", "Green Tea", "Tea"), tags)

        val teaMatches = TimerMath.filterTagSuggestions("te", tags)
        assertEquals(listOf("Tea", "Green Tea"), teaMatches)
    }

    @Test
    fun timer_preset_and_recent_labels_codecs_roundtrip() {
        val slots = listOf(
            TimerPreset(60, "Espresso", true),
            null,
            TimerPreset(600, "Pasta | Al Dente", false),
            TimerPreset(900, "", true)
        )
        val decoded = TimerPresetSlotsCodec.decode(TimerPresetSlotsCodec.encode(slots))
        assertEquals(4, decoded.size)
        assertEquals(slots[0], decoded[0])
        assertNull(decoded[1])
        assertEquals(slots[2], decoded[2])
        assertEquals(slots[3], decoded[3])

        val tags = listOf("Pasta", "Tea", "Laundry")
        assertEquals(tags, RecentTimerLabelsCodec.decode(RecentTimerLabelsCodec.encode(tags)))
    }
}
