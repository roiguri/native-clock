package com.roiguri.burstalarm.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveLayoutTest {

    @Test
    fun resolvesStandardPhonePortraitAndLandscape() {
        assertEquals(BurstWindowLayout.PORTRAIT_COMPACT, AdaptiveLayoutMath.resolveWindowLayout(390f, 844f))
        assertEquals(BurstWindowLayout.PORTRAIT_COMPACT, AdaptiveLayoutMath.resolveWindowLayout(412f, 915f))
        assertEquals(BurstWindowLayout.LANDSCAPE_COMPACT, AdaptiveLayoutMath.resolveWindowLayout(844f, 390f))
        assertEquals(BurstWindowLayout.LANDSCAPE_COMPACT, AdaptiveLayoutMath.resolveWindowLayout(915f, 412f))
        assertEquals(BurstWindowLayout.LANDSCAPE_COMPACT, AdaptiveLayoutMath.resolveWindowLayout(667f, 360f))
    }

    @Test
    fun fallsBackToPortraitOnTinySplitScreenSquare() {
        assertEquals(BurstWindowLayout.PORTRAIT_COMPACT, AdaptiveLayoutMath.resolveWindowLayout(400f, 380f))
        assertEquals(BurstWindowLayout.PORTRAIT_COMPACT, AdaptiveLayoutMath.resolveWindowLayout(539f, 400f))
        assertEquals(BurstWindowLayout.LANDSCAPE_COMPACT, AdaptiveLayoutMath.resolveWindowLayout(540f, 400f))
    }

    @Test
    fun resolvesFoldablesAndTablets() {
        assertEquals(BurstWindowLayout.MEDIUM_SPLIT, AdaptiveLayoutMath.resolveWindowLayout(841f, 673f))
        assertEquals(BurstWindowLayout.MEDIUM_CENTERED, AdaptiveLayoutMath.resolveWindowLayout(673f, 841f))
        assertEquals(BurstWindowLayout.MEDIUM_CENTERED, AdaptiveLayoutMath.resolveWindowLayout(800f, 1280f))
        assertEquals(BurstWindowLayout.EXPANDED_TWO_PANE, AdaptiveLayoutMath.resolveWindowLayout(1180f, 720f))
        assertEquals(BurstWindowLayout.EXPANDED_TWO_PANE, AdaptiveLayoutMath.resolveWindowLayout(1000f, 560f))
        assertEquals(BurstWindowLayout.MEDIUM_SPLIT, AdaptiveLayoutMath.resolveWindowLayout(999f, 600f))
        assertEquals(BurstWindowLayout.MEDIUM_SPLIT, AdaptiveLayoutMath.resolveWindowLayout(1024f, 540f))
        assertEquals(BurstWindowLayout.LANDSCAPE_COMPACT, AdaptiveLayoutMath.resolveWindowLayout(1024f, 500f))
    }

    @Test
    fun computesLandscapeDialSizesWithoutClipping() {
        // Phone 844x390 (~344dp usable height, ~348dp dial pane)
        assertEquals(336f, AdaptiveLayoutMath.computeLandscapeDialSizeDp(348f, 344f, isFoldableSplit = false), 0.01f)
        // Small phone 667x360 (~320dp usable height, ~286dp dial pane)
        assertEquals(282f, AdaptiveLayoutMath.computeLandscapeDialSizeDp(286f, 320f, isFoldableSplit = false), 0.01f)
        // Unfolded foldable 841x673 (~630dp usable height, ~380dp dial pane)
        assertEquals(362f, AdaptiveLayoutMath.computeLandscapeDialSizeDp(380f, 630f, isFoldableSplit = true), 0.01f)
        // Clamped floor for tiny windows
        assertEquals(220f, AdaptiveLayoutMath.computeLandscapeDialSizeDp(180f, 190f, isFoldableSplit = false), 0.01f)
    }

    @Test
    fun ringingActionWidthAndModalHelpersStayErgonomic() {
        assertEquals(286f, AdaptiveLayoutMath.computeRingingActionWidthDp(667f), 0.01f)
        assertEquals(340f, AdaptiveLayoutMath.computeRingingActionWidthDp(844f), 0.01f)
        assertEquals(380f, AdaptiveLayoutMath.computeRingingActionWidthDp(1180f), 0.01f)

        assertTrue(AdaptiveLayoutMath.useLandscapeModalLayout(844f, 390f))
        assertFalse(AdaptiveLayoutMath.useLandscapeModalLayout(390f, 844f))
        assertFalse(AdaptiveLayoutMath.useLandscapeModalLayout(1180f, 720f))
        assertTrue(AdaptiveLayoutMath.isTightLandscape(667f))
        assertFalse(AdaptiveLayoutMath.isTightLandscape(844f))
    }
}
