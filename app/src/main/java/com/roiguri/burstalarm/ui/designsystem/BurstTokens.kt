package com.roiguri.burstalarm.ui.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.roiguri.burstalarm.R

/**
 * Canonical spacing, shape, stroke, and motion tokens for the
 * "Horological Expressive" design system (see repo-root DESIGN.md).
 */
object BurstTokens {
    val SheetTopCorner = 32.dp
    val SheetTopShape = RoundedCornerShape(topStart = SheetTopCorner, topEnd = SheetTopCorner)

    val SectionCardCorner = 24.dp
    val SectionCardCornerCompact = 20.dp

    val InnerCardCorner = 22.dp
    val InnerCardCornerCompact = 18.dp

    val CardBorderWidth = 1.dp
    val DividerThickness = 0.75.dp

    val ScreenPaddingHorizontal = 20.dp
    val ScreenPaddingHorizontalMedium = 24.dp
    val SheetPaddingHorizontal = 20.dp
    val SheetPaddingHorizontalCompact = 18.dp

    const val SegmentTransitionDurationMs = 160
}

/**
 * Shared typography helpers for hero clock/timer/stopwatch readouts.
 */
object BurstFonts {
    @OptIn(ExperimentalTextApi::class)
    @Composable
    fun rememberExpressiveClockFont(
        weight: Int = 640,
        width: Float = 106f
    ): FontFamily = remember(weight, width) {
        FontFamily(
            Font(
                resId = R.font.fredoka_bold,
                weight = FontWeight.Bold,
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(weight),
                    FontVariation.width(width)
                )
            )
        )
    }
}
