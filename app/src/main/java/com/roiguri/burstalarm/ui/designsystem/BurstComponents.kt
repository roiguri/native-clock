package com.roiguri.burstalarm.ui.designsystem

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.ui.theme.BurstColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Prevents Material 3 ModalBottomSheet from entering an upward fling/spring oscillation
 * loop when the user drags the sheet down and flicks back up while inner content is at top.
 * Attach via `Modifier.nestedScroll(rememberAntiBounceSheetNestedScroll())`.
 */
@Composable
fun rememberAntiBounceSheetNestedScroll(): NestedScrollConnection = remember {
    object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset {
            return if (available.y < 0f) Offset(0f, available.y) else Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            return if (available.y < 0f) Velocity(0f, available.y) else Velocity.Zero
        }
    }
}

/**
 * Clean, minimal drag handle pill for Horological Expressive modal sheets,
 * avoiding Material 3's default active/pressed state-layer box artifact.
 */
@Composable
fun BurstSheetDragHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 36.dp, height = 4.dp)
                .clip(CircleShape)
                .background(BurstColors.Outline.copy(alpha = 0.35f))
        )
    }
}

/**
 * Canonical portrait modal bottom sheet for Burst Alarm using Material 3 1.5's
 * [rememberBottomSheetState], [BurstTokens.SheetTopShape], [BurstSheetDragHandle],
 * and zero double-insets (content handles `navigationBarsPadding()`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BurstModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    ),
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        containerColor = BurstColors.Surface,
        shape = BurstTokens.SheetTopShape,
        dragHandle = { BurstSheetDragHandle() },
        contentWindowInsets = { WindowInsets(0) },
        content = content
    )
}

/**
 * Accessible "Done" pill button used in modal sheet and dialog headers.
 */
@Composable
fun BurstDonePill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    label: String = "Done"
) {
    Box(
        modifier = modifier
            .then(if (compact) Modifier else Modifier.minimumInteractiveComponentSize())
            .clip(CircleShape)
            .background(BurstColors.SurfaceHigh)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(
                horizontal = if (compact) 14.dp else 16.dp,
                vertical = if (compact) 7.dp else 9.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = if (compact) 12.5.sp else 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = BurstColors.OnSurface
        )
    }
}

/**
 * Pinned header for modal sheets and landscape dialogs, with a subtle hairline divider.
 */
@Composable
fun BurstSheetHeader(
    title: String,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    compact: Boolean = false,
    doneLabel: String = "Done",
    showDivider: Boolean = true
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (compact) {
                        Modifier.padding(
                            horizontal = BurstTokens.SheetPaddingHorizontalCompact,
                            vertical = 12.dp
                        )
                    } else {
                        Modifier
                            .padding(horizontal = BurstTokens.SheetPaddingHorizontal)
                            .padding(bottom = 12.dp)
                    }
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (compact) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = 18.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.OnSurface
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 12.sp,
                            color = BurstColors.OnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.OnSurface
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 12.5.sp,
                            color = BurstColors.OnSurfaceVariant
                        )
                    }
                }
            }
            BurstDonePill(
                onClick = onDone,
                compact = compact,
                label = doneLabel
            )
        }
        if (showDivider) {
            HorizontalDivider(color = BurstColors.SubtleHairline)
        }
    }
}

/**
 * Grouped section with an uppercase tracked eyebrow label and a bordered SurfaceLowest card.
 */
@Composable
fun BurstSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(
        if (compact) BurstTokens.SectionCardCornerCompact else BurstTokens.SectionCardCorner
    )
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp)
    ) {
        Text(
            text = title,
            fontSize = if (compact) 10.sp else 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            color = BurstColors.Outline,
            modifier = Modifier.padding(start = 6.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(BurstColors.SurfaceLowest)
                .border(BurstTokens.CardBorderWidth, BurstColors.SubtleHairline, shape),
            content = content
        )
    }
}

/**
 * Circular tonal icon container used as the leading visual in card rows.
 */
@Composable
fun BurstIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    containerColor: Color = BurstColors.SurfaceLow,
    iconTint: Color = BurstColors.OnSurfaceVariant,
    compact: Boolean = false
) {
    Box(
        modifier = modifier
            .size(if (compact) 30.dp else 36.dp)
            .clip(CircleShape)
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(if (compact) 16.dp else 18.dp)
        )
    }
}

/**
 * Subtle hairline divider aligned with row copy after a leading [BurstIconBadge].
 */
@Composable
fun BurstInsetDivider(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    HorizontalDivider(
        modifier = modifier.padding(
            start = if (compact) 52.dp else 66.dp,
            end = if (compact) 12.dp else 16.dp
        ),
        thickness = BurstTokens.DividerThickness,
        color = BurstColors.SubtleHairline
    )
}

/**
 * Pill-shaped segmented control with a smooth spring-sliding Primary thumb indicator
 * and tactile clock-tick haptics.
 */
@Composable
fun <T> BurstSegmentedControl(
    options: List<T>,
    selected: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (options.isEmpty()) return
    val view = LocalView.current
    val outerPad = if (compact) 3.dp else 4.dp
    val segHeight = if (compact) 30.dp else 36.dp
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "segmentIndicatorIndex"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(BurstColors.SurfaceLow)
            .border(BurstTokens.DividerThickness, BurstColors.SubtleHairline, CircleShape)
            .padding(outerPad)
    ) {
        val count = options.size
        val slotWidth = maxWidth / count

        // Sliding active pill indicator
        Box(
            modifier = Modifier
                .width(slotWidth)
                .height(segHeight)
                .graphicsLayer {
                    translationX = animatedIndex * slotWidth.toPx()
                }
                .clip(CircleShape)
                .background(BurstColors.Primary)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) BurstColors.OnPrimary else BurstColors.OnSurfaceVariant,
                    animationSpec = tween(durationMillis = BurstTokens.SegmentTransitionDurationMs),
                    label = "segmentText"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(segHeight)
                        .clip(CircleShape)
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = {
                                if (!isSelected) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onSelect(option)
                                }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = labelFor(option),
                        fontSize = if (compact) 12.sp else 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Material 3 Switch styled consistently with the Burst Alarm palette and clock-tick haptics.
 */
@Composable
fun BurstSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val view = LocalView.current
    Switch(
        checked = checked,
        onCheckedChange = { next ->
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onCheckedChange(next)
        },
        modifier = modifier,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = BurstColors.Primary,
            uncheckedThumbColor = BurstColors.SurfaceLowest,
            uncheckedTrackColor = BurstColors.SurfaceHighest,
            uncheckedBorderColor = BurstColors.Outline.copy(alpha = 0.25f)
        )
    )
}

/**
 * Canonical confirmation dialog for destructive and high-stakes actions.
 * Uses [BurstColors.Error] / [BurstColors.OnError] when [destructive] is true,
 * or [BurstColors.Primary] / White otherwise, with tactile clock-tick haptics on confirm.
 */
@Composable
fun BurstConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "Cancel",
    destructive: Boolean = true
) {
    val view = LocalView.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BurstColors.Surface,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = BurstColors.OnSurface
            )
        },
        text = {
            Text(
                text = message,
                fontSize = 14.sp,
                color = BurstColors.OnSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onConfirm()
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (destructive) BurstColors.Error else BurstColors.Primary,
                    contentColor = if (destructive) BurstColors.OnError else Color.White
                )
            ) {
                Text(confirmLabel, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissLabel, color = BurstColors.OnSurfaceVariant)
            }
        }
    )
}

/**
 * Deliberate, tall horizontal Slide-to-Dismiss control shared across Alarm and Timer
 * ringing screens for consistent muscle memory, progressive ember fill, double-trigger
 * protection, and generous touch ergonomics.
 */
@Composable
fun BurstSlideToDismissBar(
    label: String,
    icon: ImageVector,
    onDismissed: () -> Unit,
    modifier: Modifier = Modifier,
    iconContentDescription: String = label,
    trackHeight: Dp = 80.dp
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val horizontalPad = 6.dp
    val thumbSize = trackHeight - horizontalPad * 2

    val dragOffsetPx = remember { Animatable(0f) }
    var triggered by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(trackHeight)
            .shadow(4.dp, CircleShape, ambientColor = BurstColors.Primary.copy(alpha = 0.14f))
            .clip(CircleShape)
            .background(BurstColors.SurfaceContainer)
            .border(1.5.dp, BurstColors.Primary.copy(alpha = 0.30f), CircleShape)
            .padding(horizontalPad),
        contentAlignment = Alignment.CenterStart
    ) {
        val maxSlidePx = with(density) { (maxWidth - thumbSize).toPx().coerceAtLeast(1f) }
        val progress = (dragOffsetPx.value / maxSlidePx).coerceIn(0f, 1f)

        // Directional ember trail filling from the start edge behind the thumb
        val trailWidth = thumbSize + with(density) { dragOffsetPx.value.toDp() }
        Box(
            modifier = Modifier
                .width(trailWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(BurstColors.Primary.copy(alpha = 0.18f + progress * 0.24f))
        )

        // Centered instructional label + chevron (fades out as user slides)
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .alpha((1f - progress * 1.4f).coerceIn(0f, 1f)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Spacer(modifier = Modifier.width(thumbSize * 0.52f))
            Text(
                text = label,
                fontSize = if (trackHeight < 76.dp) 15.5.sp else 16.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = BurstColors.OnSurface,
                maxLines = 1,
                softWrap = false
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = BurstColors.Primary,
                modifier = Modifier.size(22.dp)
            )
        }

        // Draggable Ember Thumb
        Box(
            modifier = Modifier
                .offset { IntOffset(dragOffsetPx.value.roundToInt(), 0) }
                .size(thumbSize)
                .shadow(4.dp, CircleShape, ambientColor = BurstColors.Primary.copy(alpha = 0.22f))
                .clip(CircleShape)
                .background(BurstColors.Primary)
                .draggable(
                    orientation = Orientation.Horizontal,
                    enabled = !triggered,
                    state = rememberDraggableState { delta ->
                        scope.launch {
                            val next = (dragOffsetPx.value + delta).coerceIn(0f, maxSlidePx)
                            dragOffsetPx.snapTo(next)
                        }
                    },
                    onDragStopped = {
                        if (dragOffsetPx.value >= maxSlidePx * 0.80f) {
                            triggered = true
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            scope.launch {
                                dragOffsetPx.animateTo(maxSlidePx, tween(120))
                                onDismissed()
                            }
                        } else {
                            scope.launch {
                                dragOffsetPx.animateTo(
                                    0f,
                                    spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        }
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = iconContentDescription,
                tint = Color.White,
                modifier = Modifier.size(if (trackHeight < 76.dp) 25.dp else 28.dp)
            )
        }
    }
}
