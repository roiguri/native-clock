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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.R
import com.roiguri.burstalarm.model.AlarmCluster
import com.roiguri.burstalarm.model.AlarmInstance
import com.roiguri.burstalarm.ui.AdaptiveLayoutMath
import com.roiguri.burstalarm.ui.BurstWindowLayout
import com.roiguri.burstalarm.ui.designsystem.BurstFonts
import com.roiguri.burstalarm.ui.theme.BurstAlarmTheme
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
 * Adapts to a nightstand 2-column split in landscape with a width-capped slide track.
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
    val upcomingEnabled = cluster.instances.drop(safeIndex + 1).filter { it.isEnabled }
    val remaining = upcomingEnabled.size
    val nextEnabledInst = upcomingEnabled.firstOrNull()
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
    val isPmNow = PolarDialMath.mod1440(nowMinuteOfDay) >= 720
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
    val bubblyClockFont = BurstFonts.rememberExpressiveClockFont(weight = 680, width = 110f)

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

    val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(BurstColors.Surface)
            .windowInsetsPadding(safeInsets)
    ) {
        val windowLayout = AdaptiveLayoutMath.resolveWindowLayout(maxWidth.value, maxHeight.value)

        if (windowLayout.isWideHorizontal) {
            val isTight = AdaptiveLayoutMath.isTightLandscape(maxWidth.value)
            val isLarge = windowLayout == BurstWindowLayout.EXPANDED_TWO_PANE
            val actionW = AdaptiveLayoutMath.computeRingingActionWidthDp(maxWidth.value).dp
            val clockSize = when {
                isLarge -> 132.sp
                isTight -> 80.sp
                else -> 102.sp
            }
            val splitGap = when {
                isLarge -> 48.dp
                isTight -> 16.dp
                else -> 30.dp
            }
            val nextGapMin = nextEnabledInst?.let { next ->
                val raw = PolarDialMath.mod1440(next.minuteOfDay - currentInst.minuteOfDay)
                if (raw in 1..180) raw else cluster.intervalMinutes
            } ?: cluster.intervalMinutes

            // Bedside / Nightstand 2-Column Split
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = if (isTight) 16.dp else 28.dp,
                        vertical = if (isTight) 10.dp else 14.dp
                    ),
                horizontalArrangement = Arrangement.spacedBy(splitGap, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Hero Live Wall Clock Pane
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isLarge) 16.dp else 10.dp)
                ) {
                    RingingStatusHeader(
                        isLastOfBurst = isLastOfBurst,
                        isBurst = cluster.isBurst,
                        period = period,
                        dotAlpha = dotAlpha,
                        pillContainer = true
                    )

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = PolarDialMath.formatTimeShort(nowMinuteOfDay, is24Hour),
                            style = TextStyle(
                                fontFamily = bubblyClockFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = clockSize,
                                lineHeight = clockSize * 0.98f,
                                letterSpacing = (-2).sp,
                                fontFeatureSettings = "tnum",
                                platformStyle = noFontPad
                            ),
                            maxLines = 1,
                            softWrap = false,
                            color = BurstColors.OnSurface
                        )
                        if (!is24Hour) {
                            Text(
                                text = if (isPmNow) "PM" else "AM",
                                style = TextStyle(
                                    fontFamily = bubblyClockFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = (clockSize.value * 0.24f).sp,
                                    platformStyle = noFontPad
                                ),
                                color = BurstColors.OnSurfaceVariant,
                                modifier = Modifier.padding(bottom = (clockSize.value * 0.14f).dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isDaytime) Icons.Rounded.LightMode else Icons.Rounded.NightsStay,
                            contentDescription = null,
                            tint = BurstColors.Primary,
                            modifier = Modifier.size(if (isLarge) 18.dp else 16.dp)
                        )
                        Text(
                            text = alarmSubtitle,
                            fontSize = if (isLarge) 15.5.sp else 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = BurstColors.OnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "•",
                            fontSize = 13.sp,
                            color = BurstColors.OutlineVariant
                        )
                        Text(
                            text = dateLabel,
                            fontSize = if (isLarge) 14.5.sp else 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = BurstColors.OnSurface.copy(alpha = 0.62f),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Subtle Vertical Hairline Divider
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight(if (isLarge) 0.48f else 0.62f)
                        .background(BurstColors.SubtleHairline)
                )

                // Right Constrained Action Pane (keeps slide distance ergonomic)
                Column(
                    modifier = Modifier
                        .width(actionW)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(if (isTight) 10.dp else 12.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (cluster.isBurst) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(BurstColors.SurfaceLow)
                                .border(
                                    width = 1.dp,
                                    color = if (isLastOfBurst) {
                                        BurstColors.Primary.copy(alpha = 0.34f)
                                    } else {
                                        BurstColors.SubtleHairline
                                    },
                                    shape = RoundedCornerShape(22.dp)
                                )
                                .padding(horizontal = 15.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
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
                                    letterSpacing = 1.1.sp,
                                    color = BurstColors.OnSurfaceVariant.copy(alpha = 0.78f)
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

                            BurstProgressBar(
                                count = total,
                                activeIndex = safeIndex,
                                barHeight = 9.dp
                            )

                            if (isLastOfBurst) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = BurstColors.Primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Last alarm — no more follow-ups",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BurstColors.Primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val nextLabel = if (nextEnabledInst != null) {
                                        "Next at ${PolarDialMath.formatTime(nextEnabledInst.minuteOfDay, is24Hour)} · in ${nextGapMin}m"
                                    } else {
                                        "Next in ${cluster.intervalMinutes}m"
                                    }
                                    Text(
                                        text = nextLabel,
                                        style = TextStyle(
                                            fontFamily = FontFamily.SansSerif,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 11.5.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = BurstColors.OnSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .padding(start = 6.dp)
                                            .clip(CircleShape)
                                            .background(BurstColors.SurfaceHigh)
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "$remaining left",
                                            style = TextStyle(
                                                fontFamily = FontFamily.SansSerif,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 10.5.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = BurstColors.OnSurface
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(BurstColors.SurfaceLow)
                                .border(1.dp, BurstColors.SubtleHairline, RoundedCornerShape(20.dp))
                                .padding(horizontal = 15.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isSnooze) "Snoozed alarm" else "Single alarm",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = BurstColors.OnSurfaceVariant
                            )
                            Text(
                                text = scheduledTimeStr,
                                style = TextStyle(
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = BurstColors.OnSurface
                            )
                        }
                    }

                    if (showImUpButton && remaining > 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .shadow(1.5.dp, CircleShape, ambientColor = Color(0x0D1A1C1B))
                                .clip(CircleShape)
                                .background(BurstColors.SurfaceHigh)
                                .border(1.dp, BurstColors.OutlineVariant.copy(alpha = 0.30f), CircleShape)
                                .clickable(onClick = onImUpCancelRemaining)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = BurstColors.Secondary,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "I'm Up · Cancel $remaining Remaining",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = BurstColors.OnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (isFinalAlarm) {
                        Button(
                            onClick = onSnooze,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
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
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Snooze +5m",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    SlideToDismissBar(
                        label = if (isLastOfBurst) "Slide to dismiss final" else "Slide to dismiss",
                        onDismissed = onDismissCurrent,
                        trackHeight = 62.dp
                    )
                }
            }
        } else {
            val isTinySplitScreen = maxHeight < AdaptiveLayoutMath.COMPACT_HEIGHT_MAX_DP.dp
            val isMediumPortrait = windowLayout == BurstWindowLayout.MEDIUM_CENTERED
            val portraitModifier = Modifier
                .fillMaxSize()
                .then(if (isTinySplitScreen) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = 20.dp, vertical = if (isTinySplitScreen) 10.dp else 18.dp)

            Column(
                modifier = portraitModifier,
                verticalArrangement = if (isTinySplitScreen) Arrangement.spacedBy(16.dp) else Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. Top Header
                RingingStatusHeader(
                    isLastOfBurst = isLastOfBurst,
                    isBurst = cluster.isBurst,
                    period = period,
                    dotAlpha = dotAlpha,
                    pillContainer = false
                )

                // 2. Center Bubbly Expressive Clock Display
                Column(
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val clockSp = if (isTinySplitScreen) 76.sp else 108.sp
                    Text(
                        text = PolarDialMath.formatTimeShort(nowMinuteOfDay, is24Hour),
                        style = TextStyle(
                            fontFamily = bubblyClockFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = clockSp,
                            lineHeight = clockSp * 1.02f,
                            letterSpacing = (-2).sp,
                            fontFeatureSettings = "tnum",
                            platformStyle = noFontPad
                        ),
                        maxLines = 1,
                        softWrap = false,
                        color = BurstColors.OnSurface
                    )

                    Spacer(modifier = Modifier.height(if (isTinySplitScreen) 6.dp else 10.dp))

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
                        Spacer(modifier = Modifier.height(if (isTinySplitScreen) 18.dp else 40.dp))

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

                            BurstProgressBar(
                                count = total,
                                activeIndex = safeIndex,
                                barHeight = 8.dp
                            )

                            Spacer(modifier = Modifier.height(4.dp))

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

                // 3. Bottom Controls (capped width on medium/tablet portrait for ergonomic swipe)
                Column(
                    modifier = Modifier
                        .then(if (isMediumPortrait) Modifier.widthIn(max = 400.dp) else Modifier)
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

                    SlideToDismissBar(
                        label = if (isLastOfBurst) "Slide to dismiss final" else "Slide to dismiss",
                        onDismissed = onDismissCurrent,
                        modifier = Modifier.widthIn(max = 380.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RingingStatusHeader(
    isLastOfBurst: Boolean,
    isBurst: Boolean,
    period: String,
    dotAlpha: Float,
    pillContainer: Boolean
) {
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
                color = BurstColors.Primary,
                maxLines = 1
            )
        }
    } else {
        val baseMod = if (pillContainer) {
            Modifier
                .clip(CircleShape)
                .background(BurstColors.SurfaceLow)
                .border(1.dp, BurstColors.SubtleHairline, CircleShape)
                .padding(horizontal = 12.dp, vertical = 5.dp)
        } else {
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp)
        }
        Row(
            modifier = baseMod,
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
                text = if (isBurst) "${period.uppercase()} BURST" else "${period.uppercase()} ALARM",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.4.sp,
                color = BurstColors.OnSurfaceVariant.copy(alpha = 0.78f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BurstProgressBar(
    count: Int,
    activeIndex: Int,
    barHeight: Dp
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(barHeight),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (idx in 0 until count) {
            val isCurrent = idx == activeIndex
            Box(
                modifier = Modifier
                    .weight(if (isCurrent) 1.6f else 1f)
                    .height(barHeight)
                    .clip(CircleShape)
                    .background(
                        when {
                            isCurrent -> BurstColors.Primary
                            idx < activeIndex -> BurstColors.OnSurface.copy(alpha = 0.22f)
                            else -> BurstColors.SurfaceHighest
                        }
                    )
            )
        }
    }
}

@Composable
private fun SlideToDismissBar(
    label: String,
    onDismissed: () -> Unit,
    modifier: Modifier = Modifier,
    trackHeight: Dp = 68.dp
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
                fontSize = if (trackHeight < 66.dp) 14.5.sp else 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = BurstColors.OnSurface,
                maxLines = 1,
                softWrap = false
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
                modifier = Modifier.size(if (trackHeight < 66.dp) 22.dp else 24.dp)
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 844, heightDp = 390, name = "Ringing Landscape Mid-Burst")
@Composable
private fun RingingScreenLandscapePreview() {
    val sample = AlarmCluster(
        id = 1L,
        startTimeMinutes = 420,
        intervalMinutes = 5,
        label = "Morning",
        instances = (0..4).map { i -> AlarmInstance(id = i.toLong(), minuteOfDay = 420 + i * 5) }
    )
    BurstAlarmTheme(darkTheme = true, is24Hour = true) {
        RingingScreen(
            cluster = sample,
            currentInstanceIndex = 1,
            showImUpButton = true,
            onImUpCancelRemaining = {},
            onSnooze = {},
            onDismissCurrent = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 844, heightDp = 390, name = "Ringing Landscape Final")
@Composable
private fun RingingScreenLandscapeFinalPreview() {
    val sample = AlarmCluster(
        id = 1L,
        startTimeMinutes = 420,
        intervalMinutes = 5,
        instances = (0..4).map { i -> AlarmInstance(id = i.toLong(), minuteOfDay = 420 + i * 5) }
    )
    BurstAlarmTheme(darkTheme = false, is24Hour = false) {
        RingingScreen(
            cluster = sample,
            currentInstanceIndex = 4,
            showImUpButton = false,
            onImUpCancelRemaining = {},
            onSnooze = {},
            onDismissCurrent = {}
        )
    }
}
