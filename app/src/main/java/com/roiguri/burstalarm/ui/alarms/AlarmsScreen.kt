package com.roiguri.burstalarm.ui.alarms

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.model.BurstPreset
import com.roiguri.burstalarm.model.DialGestureMode
import com.roiguri.burstalarm.model.DialState
import com.roiguri.burstalarm.ui.theme.BurstColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AlarmsScreen(
    dialState: DialState,
    activeCount: Int,
    nextAlarmSummary: String,
    presets: List<BurstPreset>,
    onDialStateChange: (DialState) -> Unit,
    onCycleInterval: () -> Unit,
    onNudgeStart: (Int) -> Unit,
    onArmDial: () -> Unit,
    onApplyPreset: (BurstPreset) -> Unit,
    onTogglePinPreset: (BurstPreset) -> Unit,
    onOpenBurstsSheet: () -> Unit,
    onSimulateRinging: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val alarms = remember(dialState.startMin, dialState.durationMin, dialState.intervalMin) {
        PolarDialMath.computeClusterAlarms(
            dialState.startMin,
            dialState.durationMin,
            dialState.intervalMin
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BurstColors.WarmCanvas)
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // Minimal Top Row: Active Bursts Pill + Ringing Preview Icon
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(BurstColors.SurfaceContainer)
                    .clickable(onClick = onOpenBurstsSheet)
                    .padding(start = 8.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(BurstColors.Ink),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = activeCount.toString(),
                        color = BurstColors.WarmCanvas,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = nextAlarmSummary,
                    color = BurstColors.Ink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace
                )
            }

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(BurstColors.SurfaceContainer)
                    .clickable(onClick = onSimulateRinging),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Simulate ringing",
                    tint = BurstColors.InkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Hero Two-Band 24-Hour Polar Dial
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PolarDial(
                    dialState = dialState,
                    onStateChange = onDialStateChange,
                    onCycleInterval = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCycleInterval()
                    }
                )
                Spacer(modifier = Modifier.height(6.dp))
                val hintText = when (dialState.gesture) {
                    DialGestureMode.OUTER_5M -> "5m snap • Pull further out for 1m • Slide in to sweep"
                    DialGestureMode.OUTER_1M -> "1m precision • Slide back onto ring to sweep burst"
                    DialGestureMode.TANGENTIAL_SWEEP, DialGestureMode.VERNIER_SWEEP ->
                        "${alarms.size} alarms every ${dialState.intervalMin}m"
                    else -> "Sweep for burst • Pull out for 5m / 1m"
                }
                Text(
                    text = hintText,
                    fontSize = 11.sp,
                    color = BurstColors.InkSubtle
                )
            }
        }

        // Minimalist Thumb-Zone Footer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Micro-Adjust Pill Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(BurstColors.SurfaceLow)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(-15, -5, -1, 1, 5, 15).forEach { delta ->
                    val isOneMin = delta == -1 || delta == 1
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNudgeStart(delta)
                            }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (delta > 0) "+$delta" else "$delta",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isOneMin) BurstColors.Ink else BurstColors.InkMuted
                        )
                    }
                }
            }

            // Auto-Populated Recent & Pinned Quick-Arm Chips (long-press to pin/unpin)
            if (presets.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.take(3).forEach { preset ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (preset.isPinned) BurstColors.TerracottaContainer.copy(alpha = 0.65f)
                                    else BurstColors.SurfaceLow
                                )
                                .combinedClickable(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onApplyPreset(preset)
                                    },
                                    onLongClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onTogglePinPreset(preset)
                                    }
                                )
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (preset.isPinned) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = "Pinned",
                                        tint = BurstColors.OnTerracottaContainer,
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                }
                                Text(
                                    text = PolarDialMath.formatTime24h(preset.startTimeMinutes),
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = BurstColors.Ink
                                )
                            }
                            Text(
                                text = if (preset.count > 1) "${preset.count}×${preset.intervalMinutes}m" else "1×",
                                fontSize = 10.sp,
                                color = if (preset.isPinned) BurstColors.OnTerracottaContainer else BurstColors.InkMuted
                            )
                        }
                    }
                }
            }

            // Expressive Primary Pill CTA
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onArmDial()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BurstColors.Terracotta,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = if (alarms.size > 1) {
                        "Arm ${alarms.size} Alarms"
                    } else {
                        "Arm ${PolarDialMath.formatTime24h(alarms.first())}"
                    },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
