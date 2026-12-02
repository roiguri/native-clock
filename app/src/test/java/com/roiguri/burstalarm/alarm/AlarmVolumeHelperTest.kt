package com.roiguri.burstalarm.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmVolumeHelperTest {

    @Test
    fun evaluate_sevenStepScale_mutedAndLowThresholds() {
        val muted = AlarmVolumeHelper.evaluate(currentVolume = 0, maxVolume = 7)
        assertTrue(muted.isMuted)
        assertTrue(muted.isLow)
        assertEquals(0, muted.percent)
        assertEquals("Alarm volume is muted", muted.headline)

        val step1 = AlarmVolumeHelper.evaluate(currentVolume = 1, maxVolume = 7)
        assertFalse(step1.isMuted)
        assertTrue(step1.isLow)
        assertEquals(14, step1.percent)

        val step2 = AlarmVolumeHelper.evaluate(currentVolume = 2, maxVolume = 7)
        assertFalse(step2.isMuted)
        assertTrue(step2.isLow)
        assertEquals(29, step2.percent)

        val step3 = AlarmVolumeHelper.evaluate(currentVolume = 3, maxVolume = 7)
        assertFalse(step3.isMuted)
        assertTrue(step3.isLow)
        assertEquals(43, step3.percent)

        val step4 = AlarmVolumeHelper.evaluate(currentVolume = 4, maxVolume = 7)
        assertFalse(step4.isMuted)
        assertFalse(step4.isLow)
        assertEquals(57, step4.percent)

        val full = AlarmVolumeHelper.evaluate(currentVolume = 7, maxVolume = 7)
        assertFalse(full.isMuted)
        assertFalse(full.isLow)
        assertEquals(100, full.percent)
    }

    @Test
    fun evaluate_fifteenStepScale_thresholdAtFiftyPercent() {
        val low = AlarmVolumeHelper.evaluate(currentVolume = 7, maxVolume = 15)
        assertTrue(low.isLow)
        assertEquals(47, low.percent)

        val ok = AlarmVolumeHelper.evaluate(currentVolume = 8, maxVolume = 15)
        assertFalse(ok.isLow)
        assertEquals(53, ok.percent)

        val exactHalf = AlarmVolumeHelper.evaluate(currentVolume = 5, maxVolume = 10)
        assertFalse(exactHalf.isLow)
        assertEquals(50, exactHalf.percent)
    }

    @Test
    fun evaluate_zeroMaxVolume_doesNotCrashOrWarn() {
        val status = AlarmVolumeHelper.evaluate(currentVolume = 0, maxVolume = 0)
        assertFalse(status.isMuted)
        assertFalse(status.isLow)
        assertEquals(100, status.percent)
    }

    @Test
    fun evaluate_doesNotClampCurrentUpToMinVolume() {
        val status = AlarmVolumeHelper.evaluate(currentVolume = 2, maxVolume = 7, minVolume = 3)
        assertEquals(2, status.currentVolume)
        assertEquals(29, status.percent)
        assertTrue(status.isLow)
    }

    @Test
    fun evaluate_streamMutedWithNonZeroVolume_reportsMutedAndLow() {
        val status = AlarmVolumeHelper.evaluate(
            currentVolume = 1,
            maxVolume = 7,
            isStreamMuted = true
        )
        assertTrue(status.isMuted)
        assertTrue(status.isLow)
        assertEquals(0, status.percent)
        assertEquals("Alarm volume is muted", status.headline)
    }

    @Test
    fun recommendedVolume_computesSensibleDefaults() {
        assertEquals(5, AlarmVolumeHelper.recommendedVolume(7))
        assertEquals(11, AlarmVolumeHelper.recommendedVolume(15))
        assertEquals(1, AlarmVolumeHelper.recommendedVolume(1))
        assertEquals(0, AlarmVolumeHelper.recommendedVolume(0))
    }
}
