package com.roiguri.burstalarm.data

import com.roiguri.burstalarm.data.local.RepeatDaysMask
import com.roiguri.burstalarm.data.preferences.PresetSlotsCodec
import com.roiguri.burstalarm.model.BurstPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class PersistenceCodecTest {

    @Test
    fun repeatDaysMask_roundTripsAllCombinations() {
        assertEquals(0, RepeatDaysMask.toMask(emptySet()))
        assertEquals(emptySet<Int>(), RepeatDaysMask.fromMask(0))

        val weekdays = setOf(
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY
        )
        val mask = RepeatDaysMask.toMask(weekdays)
        assertEquals(weekdays, RepeatDaysMask.fromMask(mask))

        val allDays = (Calendar.SUNDAY..Calendar.SATURDAY).toSet()
        assertEquals(0b1111111, RepeatDaysMask.toMask(allDays))
        assertEquals(allDays, RepeatDaysMask.fromMask(0b1111111))
    }

    @Test
    fun presetSlotsCodec_roundTripsNullsAndSpecialLabels() {
        val slots = listOf(
            BurstPreset(startTimeMinutes = 420, count = 5, intervalMinutes = 5, isPinned = true, label = "Work | Early\\AM"),
            null,
            BurstPreset(startTimeMinutes = 1435, count = 4, intervalMinutes = 3, isPinned = false, label = "")
        )
        val encoded = PresetSlotsCodec.encode(slots)
        val decoded = PresetSlotsCodec.decode(encoded)

        assertEquals(3, decoded.size)
        assertEquals(slots[0], decoded[0])
        assertNull(decoded[1])
        assertEquals(slots[2], decoded[2])
    }

    @Test
    fun presetSlotsCodec_fallsBackToDefaultsOnMalformedInput() {
        assertEquals(PresetSlotsCodec.defaultSlots(), PresetSlotsCodec.decode(null))
        assertEquals(PresetSlotsCodec.defaultSlots(), PresetSlotsCodec.decode(""))
        assertEquals(PresetSlotsCodec.defaultSlots(), PresetSlotsCodec.decode("corrupt|data"))
    }
}
