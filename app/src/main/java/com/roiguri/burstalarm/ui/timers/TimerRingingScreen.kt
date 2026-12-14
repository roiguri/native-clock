package com.roiguri.burstalarm.ui.timers

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.model.TimerMath
import com.roiguri.burstalarm.ui.AdaptiveLayoutMath
import com.roiguri.burstalarm.ui.designsystem.BurstFonts
import com.roiguri.burstalarm.ui.theme.BurstColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Full-screen lock-screen ringing experience for finished timers.
 * Matches RingingScreen's Horological Expressive visual language and Slide-to-Dismiss ergonomics.
 */
@Composable
fun TimerRingingScreen(
    label: String,
    onAddOneMinute: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var overdueSeconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            overdueSeconds += 1
        }
    }

    val clockFont = BurstFonts.rememberExpressiveClockFont(weight = 680, width = 110f)
    val noFontPad = remember { PlatformTextStyle(includeFontPadding = false) }
    val pulseTransition = rememberInfiniteTransition(label = "timerPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(BurstColors.Surface)
            .windowInsetsPadding(safeInsets)
    ) {
        val windowLayout = AdaptiveLayoutMath.resolveWindowLayout(maxWidth.value, maxHeight.value)
        val isWide = windowLayout.isWideHorizontal
        val actionWidth = AdaptiveLayoutMath.computeRingingActionWidthDp(maxWidth.value).dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TimerRingingHeaderBadge(label = label, pulseAlpha = pulseAlpha)
                    Text(
                        text = "00:00",
                        style = TextStyle(
                            fontFamily = clockFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 68.sp,
                            letterSpacing = (-2).sp,
                            fontFeatureSettings = "tnum",
                            platformStyle = noFontPad
                        ),
                        color = BurstColors.OnSurface
                    )
                    Text(
                        text = "+${TimerMath.formatCountdown(overdueSeconds * 1000L)}",
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = BurstColors.Primary
                    )
                }

                Column(
                    modifier = Modifier.width(actionWidth),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AddOneMinuteButton(onClick = onAddOneMinute)
                    TimerSlideToDismissBar(onDismiss = onDismiss)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                TimerRingingHeaderBadge(label = label, pulseAlpha = pulseAlpha)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "00:00",
                        style = TextStyle(
                            fontFamily = clockFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 84.sp,
                            letterSpacing = (-2.5).sp,
                            fontFeatureSettings = "tnum",
                            platformStyle = noFontPad
                        ),
                        color = BurstColors.OnSurface
                    )
                    Text(
                        text = "+${TimerMath.formatCountdown(overdueSeconds * 1000L)}",
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 20.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = BurstColors.Primary
                    )
                }

                Column(
                    modifier = Modifier
                        .widthIn(max = 380.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AddOneMinuteButton(onClick = onAddOneMinute)
                    TimerSlideToDismissBar(onDismiss = onDismiss)
                }
            }
        }
    }
}

@Composable
private fun TimerRingingHeaderBadge(
    label: String,
    pulseAlpha: Float
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(BurstColors.PrimaryFixed)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .alpha(pulseAlpha)
                .clip(CircleShape)
                .background(BurstColors.Primary)
        )
        Text(
            text = if (label.isNotBlank()) "${label.uppercase()} · TIME'S UP" else "TIMER FINISHED",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = BurstColors.OnPrimaryFixed
        )
    }
}

@Composable
private fun AddOneMinuteButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = BurstColors.SurfaceContainer,
            contentColor = BurstColors.OnSurface
        )
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "1:00",
            style = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                fontFeatureSettings = "tnum"
            )
        )
    }
}

@Composable
private fun TimerSlideToDismissBar(
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val thumbOffsetPx = remember { Animatable(0f) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(CircleShape)
            .background(BurstColors.SurfaceLow)
            .border(1.dp, BurstColors.SubtleHairline, CircleShape)
            .padding(6.dp)
    ) {
        val thumbSize = 56.dp
        val maxSlidePx = with(density) { (maxWidth - thumbSize).toPx().coerceAtLeast(1f) }
        val progress = (thumbOffsetPx.value / maxSlidePx).coerceIn(0f, 1f)

        Row(
            modifier = Modifier
                .fillMaxSize()
                .alpha((1f - progress * 1.4f).coerceIn(0f, 1f)),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Slide to dismiss",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = BurstColors.OnSurfaceVariant
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = BurstColors.Outline,
                modifier = Modifier.size(18.dp)
            )
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffsetPx.value.roundToInt(), 0) }
                .size(thumbSize)
                .clip(CircleShape)
                .background(BurstColors.Primary)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        scope.launch {
                            thumbOffsetPx.snapTo((thumbOffsetPx.value + delta).coerceIn(0f, maxSlidePx))
                        }
                    },
                    onDragStopped = {
                        if (thumbOffsetPx.value >= maxSlidePx * 0.72f) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDismiss()
                        } else {
                            scope.launch {
                                thumbOffsetPx.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                )
                            }
                        }
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.TimerOff,
                contentDescription = "Slide to dismiss timer",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
