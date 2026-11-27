package com.roiguri.burstalarm.ui.alarms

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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.R
import com.roiguri.burstalarm.model.AlarmCluster
import com.roiguri.burstalarm.ui.theme.BurstColors
import com.roiguri.burstalarm.ui.theme.LocalIs24Hour
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Stitch "Burst Alarm - Pixel Expressive Ringing Screen":
 * Live wall-clock Fredoka display, horizontal segmented burst timeline,
 * contextual Snooze +5m (only on final/single alarm) stacked above a deliberate
 * horizontal Slide-to-Dismiss bar, plus unmistakable Final Alarm warning state.
 */
@OptIn(ExperimentalTextApi::class)
@Composable
fun RingingScreen(
    cluster: AlarmCluster,
    currentInstanceIndex: Int,
    isSnooze: Boolean = false,
    showImUpButton: Boolean = false,
    onImUpCancelRemaining: () -> Unit,
    onSnooze: () -> Unit,
    onDismissCurrent: () -> Unit,
    modifier: Modifier = Modifier
) {
    val total = cluster.instances.size
    val safeIndex = currentInstanceIndex.coerceIn(0, (total - 1).coerceAtLeast(0))
    val currentInst = cluster.instances[safeIndex]
    val remaining = cluster.instances.drop(safeIndex + 1).count { it.isEnabled }
    val isFinalAlarm = remaining == 0
    val isLastOfBurst = cluster.isBurst && isFinalAlarm

    var nowMinuteOfDay by remember {
        val cal = Calendar.getInstance()
        mutableIntStateOf(cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE))
    }
    var dateLabel by remember {
        mutableStateOf(SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date()))
    }

    LaunchedEffect(Unit) {
        val formatter = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        while (true) {
            val cal = Calendar.getInstance()
            nowMinuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            dateLabel = formatter.format(cal.time)
            val msIntoMinute = cal.get(Calendar.SECOND) * 1000L + cal.get(Calendar.MILLISECOND)
            val delayMs = (60_000L - msIntoMinute).coerceAtLeast(500L)
            delay(delayMs)
        }
    }

    val period = PolarDialMath.periodLabel(nowMinuteOfDay)
    val isDaytime = (PolarDialMath.mod1440(nowMinuteOfDay) / 60) in 6..18
    val is24Hour = LocalIs24Hour.current
    val scheduledTimeStr = PolarDialMath.formatTime(currentInst.minuteOfDay, is24Hour)
    val customLabel = cluster.label.trim()
    val alarmSubtitle = if (isSnooze) {
        if (customLabel.isNotEmpty()) "$customLabel · Snoozed from $scheduledTimeStr" else "Snoozed from $scheduledTimeStr"
    } else if (customLabel.isNotEmpty()) {
        customLabel
    } else if (nowMinuteOfDay != PolarDialMath.mod1440(currentInst.minuteOfDay)) {
        "$period Alarm · $scheduledTimeStr"
    } else if (cluster.isBurst) {
        "$period Burst"
    } else {
        "$period Alarm"
    }
    val noFontPad = remember { PlatformTextStyle(includeFontPadding = false) }
    val bubblyClockFont = remember {
        FontFamily(
            Font(
                resId = R.font.fredoka_bold,
                weight = FontWeight.Bold,
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(680),
                    FontVariation.width(110f)
                )
            )
        )
    }

    val pulseTransition = rememberInfiniteTransition(label = "dotPulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotAlpha"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BurstColors.Surface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Top Header (escalates to unmistakable Final Alarm banner on last burst step)
        if (isLastOfBurst) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(BurstColors.PrimaryFixed)
                    .border(1.dp, BurstColors.Primary.copy(alpha = 0.4f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = BurstColors.Primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "FINAL ALARM · LAST IN BURST",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                    color = BurstColors.Primary
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .alpha(dotAlpha)
                        .clip(CircleShape)
                        .background(BurstColors.Primary)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.Alarm,
                    contentDescription = null,
                    tint = BurstColors.OnSurfaceVariant.copy(alpha = 0.72f),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (cluster.isBurst) "${period.uppercase()} BURST" else "${period.uppercase()} ALARM",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.4.sp,
                    color = BurstColors.OnSurfaceVariant.copy(alpha = 0.78f)
                )
            }
        }

        // 2. Center Bubbly Expressive Clock Display
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = PolarDialMath.formatTimeShort(nowMinuteOfDay, is24Hour),
                style = TextStyle(
                    fontFamily = bubblyClockFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 108.sp,
                    lineHeight = 110.sp,
                    letterSpacing = (-2).sp,
                    fontFeatureSettings = "tnum",
                    platformStyle = noFontPad
                ),
                maxLines = 1,
                softWrap = false,
                color = BurstColors.OnSurface
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = if (isDaytime) Icons.Rounded.LightMode else Icons.Rounded.NightsStay,
                    contentDescription = null,
                    tint = BurstColors.Primary,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = alarmSubtitle,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = BurstColors.OnSurfaceVariant
                )
                Text(
                    text = "•",
                    fontSize = 14.sp,
                    color = BurstColors.OutlineVariant
                )
                Text(
                    text = dateLabel,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = BurstColors.OnSurface.copy(alpha = 0.62f)
                )
            }

            if (cluster.isBurst) {
                Spacer(modifier = Modifier.height(40.dp))

                // Sleek Segmented Horizontal Burst Timeline Bar
                Column(
                    modifier = Modifier.fillMaxWidth(0.88f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "BURST SEQUENCE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp,
                            color = BurstColors.OnSurfaceVariant.copy(alpha = 0.72f)
                        )
                        Text(
                            text = if (isLastOfBurst) "Final ($total of $total)" else "Step ${safeIndex + 1} of $total",
                            style = TextStyle(
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = BurstColors.Primary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        cluster.instances.indices.forEach { idx ->
                            val isCurrent = idx == safeIndex
                            Box(
                                modifier = Modifier
                                    .weight(if (isCurrent) 1.6f else 1f)
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isCurrent -> BurstColors.Primary
                                            idx < safeIndex -> BurstColors.OnSurface.copy(alpha = 0.22f)
                                            else -> BurstColors.SurfaceHighest
                                        }
                                    )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Next-in pill or prominent Final Alarm notice
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLastOfBurst) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(BurstColors.PrimaryFixed.copy(alpha = 0.65f))
                                    .border(1.dp, BurstColors.Primary.copy(alpha = 0.35f), CircleShape)
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = BurstColors.Primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Last alarm — no more follow-ups",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BurstColors.OnPrimaryFixed
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(BurstColors.SurfaceLow)
                                    .border(1.dp, BurstColors.OutlineVariant.copy(alpha = 0.25f), CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Next in ${cluster.intervalMinutes}m ($remaining left)",
                                    style = TextStyle(
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.5.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = BurstColors.OnSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Bottom Controls: Optional I'm Up chip / Contextual Snooze +5m stacked above Slide-to-Dismiss
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showImUpButton && remaining > 0) {
                Row(
                    modifier = Modifier
                        .shadow(1.5.dp, CircleShape, ambientColor = Color(0x0D1A1C1B))
                        .clip(CircleShape)
                        .background(BurstColors.SurfaceHigh)
                        .border(1.dp, BurstColors.OutlineVariant.copy(alpha = 0.30f), CircleShape)
                        .clickable(onClick = onImUpCancelRemaining)
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = BurstColors.Secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "I'm Up · Cancel $remaining Remaining",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = BurstColors.OnSurface
                    )
                }
            }

            // Contextual Snooze +5m: only shown on the final alarm of a burst (or single alarms)
            if (isFinalAlarm) {
                Button(
                    onClick = onSnooze,
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .height(54.dp)
                        .border(1.dp, BurstColors.OutlineVariant.copy(alpha = 0.25f), CircleShape),
                    shape = CircleShape,
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BurstColors.SurfaceHigh,
                        contentColor = BurstColors.OnSurface
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Snooze,
                        contentDescription = null,
                        tint = BurstColors.OnSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Snooze +5m",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.5.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Deliberate Horizontal Slide-to-Dismiss Pill Bar
            SlideToDismissBar(
                label = if (isLastOfBurst) "Slide to dismiss final" else "Slide to dismiss",
                onDismissed = onDismissCurrent
            )
        }
    }
}

@Composable
private fun SlideToDismissBar(
    label: String,
    onDismissed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val trackHeight = 68.dp
    val thumbSize = 56.dp
    val horizontalPad = 6.dp

    val dragOffsetPx = remember { Animatable(0f) }
    var triggered by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(trackHeight)
            .shadow(4.dp, CircleShape, ambientColor = Color(0x24AC2D00))
            .clip(CircleShape)
            .background(BurstColors.SurfaceContainer)
            .border(1.5.dp, BurstColors.Primary.copy(alpha = 0.30f), CircleShape)
            .padding(horizontalPad),
        contentAlignment = Alignment.CenterStart
    ) {
        val maxSlidePx = with(density) { (maxWidth - thumbSize).toPx().coerceAtLeast(1f) }
        val progress = (dragOffsetPx.value / maxSlidePx).coerceIn(0f, 1f)

        // Subtle progress fill behind thumb
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(BurstColors.Primary.copy(alpha = 0.08f + progress * 0.22f))
        )

        // Centered instructional label + chevron (fades out as user slides)
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .alpha((1f - progress * 1.4f).coerceIn(0f, 1f)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Spacer(modifier = Modifier.width(24.dp))
            Text(
                text = label,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = BurstColors.OnSurface
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = BurstColors.Primary,
                modifier = Modifier.size(20.dp)
            )
        }

        // Draggable Vermilion Thumb
        Box(
            modifier = Modifier
                .offset { IntOffset(dragOffsetPx.value.roundToInt(), 0) }
                .size(thumbSize)
                .shadow(4.dp, CircleShape, ambientColor = Color(0x33AC2D00))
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
                imageVector = Icons.Rounded.AlarmOff,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
