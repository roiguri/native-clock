package com.roiguri.burstalarm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.roiguri.burstalarm.ui.theme.BurstColors

/**
 * Adaptive window layout classes derived directly from BoxWithConstraints dimensions.
 * Requires no extra dependencies and reacts immediately to rotation, split-screen,
 * foldables, and desktop windowing.
 */
enum class BurstWindowLayout {
    /** Standard portrait phone (or very small square split-screen with scroll safety). */
    PORTRAIT_COMPACT,

    /** Phone landscape or wide, short split-screen (side-by-side 2-column split). */
    LANDSCAPE_COMPACT,

    /** Unfolded foldable or compact tablet in landscape (spacious 2-column split). */
    MEDIUM_SPLIT,

    /** Unfolded foldable or tablet in portrait (width-constrained vertical column). */
    MEDIUM_CENTERED,

    /** Wide tablet landscape (persistent 2-pane composer + inline Active Bursts). */
    EXPANDED_TWO_PANE;

    val isLandscapeSplit: Boolean
        get() = this == LANDSCAPE_COMPACT || this == MEDIUM_SPLIT

    val isWideHorizontal: Boolean
        get() = this == LANDSCAPE_COMPACT || this == MEDIUM_SPLIT || this == EXPANDED_TWO_PANE
}

object AdaptiveLayoutMath {
    const val COMPACT_HEIGHT_MAX_DP = 520f
    const val MIN_SPLIT_WIDTH_DP = 540f
    const val TIGHT_LANDSCAPE_MAX_WIDTH_DP = 720f
    const val MEDIUM_MIN_WIDTH_DP = 600f
    const val EXPANDED_MIN_WIDTH_DP = 1000f
    const val EXPANDED_MIN_HEIGHT_DP = 560f
    const val LANDSCAPE_MODAL_MAX_HEIGHT_DP = 560f

    fun resolveWindowLayout(widthDp: Float, heightDp: Float): BurstWindowLayout {
        val isLandscape = widthDp > heightDp
        return when {
            widthDp >= EXPANDED_MIN_WIDTH_DP && heightDp >= EXPANDED_MIN_HEIGHT_DP ->
                BurstWindowLayout.EXPANDED_TWO_PANE
            isLandscape && widthDp >= MIN_SPLIT_WIDTH_DP && heightDp < COMPACT_HEIGHT_MAX_DP ->
                BurstWindowLayout.LANDSCAPE_COMPACT
            isLandscape && widthDp >= MEDIUM_MIN_WIDTH_DP && heightDp >= COMPACT_HEIGHT_MAX_DP ->
                BurstWindowLayout.MEDIUM_SPLIT
            widthDp >= MEDIUM_MIN_WIDTH_DP ->
                BurstWindowLayout.MEDIUM_CENTERED
            else ->
                BurstWindowLayout.PORTRAIT_COMPACT
        }
    }

    fun isTightLandscape(widthDp: Float): Boolean = widthDp < TIGHT_LANDSCAPE_MAX_WIDTH_DP

    /**
     * True when overlays (sheets/dialogs) should reorganize into horizontal 2-column
     * or end-anchored side-sheet layouts instead of tall portrait ModalBottomSheets.
     */
    fun useLandscapeModalLayout(widthDp: Float, heightDp: Float): Boolean =
        widthDp >= MIN_SPLIT_WIDTH_DP && widthDp > heightDp && heightDp < LANDSCAPE_MODAL_MAX_HEIGHT_DP

    /**
     * Computes an unclipped PolarDial diameter in dp for side-by-side landscape layouts.
     */
    fun computeLandscapeDialSizeDp(
        paneWidthDp: Float,
        paneHeightDp: Float,
        isFoldableSplit: Boolean
    ): Float {
        val maxCap = if (isFoldableSplit) 362f else 336f
        val verticalMargin = if (isFoldableSplit) 48f else 8f
        val horizontalMargin = if (isFoldableSplit) 8f else 4f
        return minOf(
            maxCap,
            paneWidthDp - horizontalMargin,
            paneHeightDp - verticalMargin
        ).coerceAtLeast(220f)
    }

    /**
     * Computes an ergonomic capped width for RingingScreen's right action pane /
     * SlideToDismissBar so swipe distance matches portrait muscle memory.
     */
    fun computeRingingActionWidthDp(widthDp: Float): Float = when {
        widthDp >= EXPANDED_MIN_WIDTH_DP -> 380f
        widthDp < TIGHT_LANDSCAPE_MAX_WIDTH_DP -> 286f
        else -> 340f
    }
}

@Composable
fun rememberUseLandscapeModalLayout(): Boolean {
    val config = LocalConfiguration.current
    return AdaptiveLayoutMath.useLandscapeModalLayout(
        widthDp = config.screenWidthDp.toFloat(),
        heightDp = config.screenHeightDp.toFloat()
    )
}

/**
 * Full-height end-anchored Modal Side Sheet for landscape windows.
 * Preserves spatial context of the Polar Dial peeking on the left while eliminating
 * the ~96dp drag-handle + tall header overhead of ModalBottomSheet.
 */
@Composable
fun AdaptiveEndSideSheet(
    onDismissRequest: () -> Unit,
    minWidth: Dp = 360.dp,
    maxWidth: Dp = 460.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val scrimInteraction = remember { MutableInteractionSource() }
    val sheetInteraction = remember { MutableInteractionSource() }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.42f))
                .clickable(
                    interactionSource = scrimInteraction,
                    indication = null,
                    onClick = onDismissRequest
                ),
            contentAlignment = Alignment.CenterEnd
        ) {
            val sheetWidth = (this.maxWidth * 0.56f).coerceIn(
                minimumValue = minOf(minWidth, this.maxWidth - 24.dp),
                maximumValue = minOf(maxWidth, this.maxWidth - 24.dp)
            )
            val sheetShape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)
            Box(
                modifier = Modifier
                    .width(sheetWidth)
                    .fillMaxHeight()
                    .shadow(16.dp, sheetShape)
                    .clip(sheetShape)
                    .background(BurstColors.Surface)
                    .border(1.dp, BurstColors.SubtleHairline, sheetShape)
                    .clickable(
                        interactionSource = sheetInteraction,
                        indication = null,
                        onClick = {}
                    )
                    .windowInsetsPadding(
                        safeInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Bottom + WindowInsetsSides.End)
                    )
                    .imePadding(),
                content = content
            )
        }
    }
}

/**
 * Centered wide modal dialog for landscape 2-column / master-detail overlays
 * (Settings, Edit Presets, Low Volume, Overlap Conflict, DirectTimeEditDialog).
 */
@Composable
fun AdaptiveWideModalDialog(
    onDismissRequest: () -> Unit,
    maxDialogWidth: Dp = 680.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val scrimInteraction = remember { MutableInteractionSource() }
    val panelInteraction = remember { MutableInteractionSource() }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.46f))
                .clickable(
                    interactionSource = scrimInteraction,
                    indication = null,
                    onClick = onDismissRequest
                )
                .windowInsetsPadding(safeInsets)
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            val panelShape = RoundedCornerShape(26.dp)
            Box(
                modifier = Modifier
                    .widthIn(max = maxDialogWidth)
                    .fillMaxWidth()
                    .shadow(16.dp, panelShape)
                    .clip(panelShape)
                    .background(BurstColors.Surface)
                    .border(1.dp, BurstColors.SubtleHairline, panelShape)
                    .clickable(
                        interactionSource = panelInteraction,
                        indication = null,
                        onClick = {}
                    ),
                content = content
            )
        }
    }
}
