package com.roiguri.burstalarm.ui.designsystem

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.ui.theme.BurstColors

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
 * Pill-shaped segmented control with animated Primary highlight and tactile clock-tick haptics.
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
    val view = LocalView.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(BurstColors.SurfaceLow)
            .border(BurstTokens.DividerThickness, BurstColors.SubtleHairline, CircleShape)
            .padding(if (compact) 3.dp else 4.dp),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) BurstColors.Primary else Color.Transparent,
                animationSpec = tween(durationMillis = BurstTokens.SegmentTransitionDurationMs),
                label = "segmentBg"
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) Color.White else BurstColors.OnSurfaceVariant,
                animationSpec = tween(durationMillis = BurstTokens.SegmentTransitionDurationMs),
                label = "segmentText"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(bgColor)
                    .clickable(
                        role = Role.RadioButton,
                        onClick = {
                            if (!isSelected) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelect(option)
                            }
                        }
                    )
                    .padding(vertical = if (compact) 6.dp else 9.dp),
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
