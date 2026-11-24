package com.roiguri.burstalarm

import com.roiguri.burstalarm.ui.alarms.PolarDialMath
import org.junit.Assert.assertEquals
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
}
