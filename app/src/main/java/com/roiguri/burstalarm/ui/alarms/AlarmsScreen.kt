package com.roiguri.burstalarm.ui.alarms

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.R
import com.roiguri.burstalarm.alarm.AlarmPermissionStatus
import com.roiguri.burstalarm.alarm.AlarmVolumeStatus
import com.roiguri.burstalarm.model.BurstPreset
import com.roiguri.burstalarm.model.DialState
import com.roiguri.burstalarm.ui.theme.BurstColors
import com.roiguri.burstalarm.ui.theme.LocalIs24Hour

@OptIn(ExperimentalFoundationApi::class, ExperimentalTextApi::class)
@Composable
fun AlarmsScreen(
    dialState: DialState,
    maxBurstAlarms: Int,
    armConfirmationText: String?,
    armFeedbackIsWarning: Boolean,
    nowMinuteOfDay: Int,
    activeCount: Int,
    nextAlarmSummary: String,
    permissionStatus: AlarmPermissionStatus,
    alarmVolumeStatus: AlarmVolumeStatus = AlarmVolumeStatus(currentVolume = 7, maxVolume = 7),
    editingSummary: String? = null,
    onCancelEdit: () -> Unit = {},
    onFixPermission: () -> Unit,
    onAdjustAlarmVolume: () -> Unit = {},
    presetSlots: List<BurstPreset?>,
    onDialStateChange: (DialState) -> Unit,
    onToggleAmPm: () -> Unit,
    onCycleInterval: () -> Unit,
    onAdjustBurstCount: (Int) -> Unit,
    onNudgeStart: (Int) -> Unit,
    onArmDial: () -> Unit,
    onApplyPreset: (BurstPreset) -> Unit,
    onTogglePinPresetSlot: (Int) -> Unit,
    onOpenPresetsSheet: (Int) -> Unit,
    onOpenBurstsSheet: () -> Unit,
    onOpenDialSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current
    val is24Hour = LocalIs24Hour.current
    var showTimeEditor by remember { mutableStateOf(false) }

    val alarms = remember(dialState.startMin, dialState.durationMin, dialState.intervalMin) {
        PolarDialMath.computeClusterAlarms(
            dialState.startMin,
            dialState.durationMin,
            dialState.intervalMin
        )
    }

    val dayTag = remember(alarms.first(), nowMinuteOfDay) {
        PolarDialMath.nextOccurrenceDayLabel(alarms.first(), nowMinuteOfDay)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BurstColors.Surface)
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(BurstColors.SecondaryFixed.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = BurstColors.Primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Text(
                    text = "Burst Alarm",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.4).sp,
                    color = BurstColors.OnSurface
                )
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenDialSettings),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(BurstColors.SurfaceLow),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Dial settings",
                        tint = BurstColors.OnSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Top Active Alarms Bar (opens Active Bursts sheet)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(1.5.dp, CircleShape, ambientColor = Color(0x0D1A1C1B))
                .clip(CircleShape)
                .background(BurstColors.SurfaceLow)
                .border(1.dp, BurstColors.SubtleHairline, CircleShape)
                .clickable(onClick = onOpenBurstsSheet)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (activeCount > 0) BurstColors.Primary else BurstColors.SurfaceDim)
                )
                Text(
                    text = nextAlarmSummary,
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.5.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = BurstColors.OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val badgeColor = if (activeCount > 0) BurstColors.Primary else BurstColors.OnSurfaceVariant
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "$activeCount armed",
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = badgeColor
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open active bursts",
                    tint = badgeColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Permission reliability warning banner (only visible if a required permission is missing)
        if (permissionStatus.hasMissingPermissions) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(BurstColors.PrimaryFixed.copy(alpha = 0.55f))
                    .border(1.dp, BurstColors.Primary.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
                    .clickable(onClick = onFixPermission)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = BurstColors.Primary,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = permissionStatus.headline,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.OnPrimaryFixed,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = permissionStatus.explanation,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        color = BurstColors.OnPrimaryFixedVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(BurstColors.Primary)
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Allow",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        } else if (alarmVolumeStatus.isLow) {
            val isMuted = alarmVolumeStatus.isMuted
            val bannerBg = if (isMuted) {
                BurstColors.PrimaryFixed.copy(alpha = 0.55f)
            } else {
                BurstColors.SecondaryFixed.copy(alpha = 0.55f)
            }
            val bannerBorder = if (isMuted) {
                BurstColors.Primary.copy(alpha = 0.28f)
            } else {
                BurstColors.Secondary.copy(alpha = 0.28f)
            }
            val accentColor = if (isMuted) BurstColors.Primary else BurstColors.Secondary
            val titleColor = if (isMuted) BurstColors.OnPrimaryFixed else BurstColors.OnSecondaryFixed
            val bodyColor = if (isMuted) BurstColors.OnPrimaryFixedVariant else BurstColors.OnSecondaryFixedVariant

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(bannerBg)
                    .border(1.dp, bannerBorder, RoundedCornerShape(18.dp))
                    .clickable(onClick = onAdjustAlarmVolume)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeDown,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = alarmVolumeStatus.headline,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Tap to raise alarm sound so you don't sleep through it.",
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        color = bodyColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accentColor)
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Raise",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Editing existing alarm banner
        if (editingSummary != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(BurstColors.TertiaryFixed.copy(alpha = 0.45f))
                    .border(1.dp, BurstColors.Tertiary.copy(alpha = 0.25f), CircleShape)
                    .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = BurstColors.Tertiary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Editing $editingSummary",
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = BurstColors.OnTertiaryFixed,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(BurstColors.SurfaceLowest.copy(alpha = 0.8f))
                        .clickable(onClick = onCancelEdit)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cancel editing",
                        tint = BurstColors.OnTertiaryFixedVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Cancel",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.OnTertiaryFixedVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Single-row Burst Controls Strip with fixed anchor positions (Today/Tomorrow never shifts layout)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(1.5.dp, CircleShape, ambientColor = Color(0x0D1A1C1B))
                .clip(CircleShape)
                .background(BurstColors.SurfaceLowest)
                .border(1.dp, BurstColors.SubtleHairline, CircleShape)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = dayTag,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = BurstColors.OnSurface,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 4.dp)
            )

            // Compact Burst Count Stepper (locked to horizontal center)
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(BurstColors.SurfaceLow)
                    .padding(horizontal = 3.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            if (alarms.size > 1) BurstColors.SurfaceHigh else Color.Transparent
                        )
                        .clickable(enabled = alarms.size > 1) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onAdjustBurstCount(-1)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Fewer alarms",
                        tint = if (alarms.size > 1) BurstColors.OnSurface else BurstColors.Outline.copy(alpha = 0.4f),
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = if (alarms.size > 1) "${alarms.size} alarms" else "1 alarm",
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = BurstColors.OnSurface,
                    maxLines = 1,
                    softWrap = false
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            if (alarms.size < maxBurstAlarms) BurstColors.SurfaceHigh else Color.Transparent
                        )
                        .clickable(enabled = alarms.size < maxBurstAlarms) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onAdjustBurstCount(1)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "More alarms",
                        tint = if (alarms.size < maxBurstAlarms) BurstColors.OnSurface else BurstColors.Outline.copy(alpha = 0.4f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            // Warm Amber Tappable Interval Pill (locked to end, dimmed when single alarm)
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .clip(CircleShape)
                    .background(
                        BurstColors.SecondaryFixed.copy(alpha = if (alarms.size > 1) 0.55f else 0.25f)
                    )
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onCycleInterval()
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timelapse,
                    contentDescription = "Cycle interval",
                    tint = BurstColors.Secondary.copy(alpha = if (alarms.size > 1) 1f else 0.55f),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Every ${dialState.intervalMin}m",
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    softWrap = false,
                    color = BurstColors.OnSecondaryFixed.copy(alpha = if (alarms.size > 1) 1f else 0.55f)
                )
                Icon(
                    imageVector = Icons.Rounded.UnfoldMore,
                    contentDescription = null,
                    tint = BurstColors.Secondary.copy(alpha = if (alarms.size > 1) 0.85f else 0.45f),
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Occlusion-free Hero Start Time (fixed position — never shifts when burst appears/disappears)
        val expressiveClockFont = remember {
            FontFamily(
                Font(
                    resId = R.font.fredoka_bold,
                    weight = FontWeight.Bold,
                    variationSettings = FontVariation.Settings(
                        FontVariation.weight(640),
                        FontVariation.width(106f)
                    )
                )
            )
        }
        val noFontPad = remember { PlatformTextStyle(includeFontPadding = false) }
        val endTimeAlpha by animateFloatAsState(
            targetValue = if (alarms.size > 1) 1f else 0f,
            animationSpec = tween(160),
            label = "endTimeAlpha"
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable { showTimeEditor = true }
                .padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = PolarDialMath.formatTime(alarms.first(), is24Hour),
                    style = TextStyle(
                        fontFamily = expressiveClockFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 40.sp,
                        lineHeight = 42.sp,
                        letterSpacing = (-1.0).sp,
                        fontFeatureSettings = "tnum",
                        platformStyle = noFontPad
                    ),
                    color = BurstColors.OnSurface,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Box(
                modifier = Modifier.height(18.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.alpha(endTimeAlpha),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "until",
                        tint = BurstColors.OnSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = PolarDialMath.formatTime(alarms.last(), is24Hour),
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.5.sp,
                            lineHeight = 16.sp,
                            fontFeatureSettings = "tnum",
                            platformStyle = noFontPad
                        ),
                        color = BurstColors.OnSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Thumb-Reach Dial Zone: generous centered single-ring horological dial
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            val responsiveDialSize = minOf(352.dp, maxWidth - 4.dp, (maxHeight - 4.dp).coerceAtLeast(240.dp))
            PolarDial(
                dialState = dialState,
                maxBurstAlarms = maxBurstAlarms,
                isEditing = editingSummary != null,
                armConfirmationText = armConfirmationText,
                armFeedbackIsWarning = armFeedbackIsWarning,
                onStateChange = onDialStateChange,
                onToggleAmPm = onToggleAmPm,
                onArmDial = onArmDial,
                dialSize = responsiveDialSize
            )
        }

        // Compact Bottom 3-Slot Presets Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PRESETS",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.9.sp,
                    color = BurstColors.OnSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable { onOpenPresetsSheet(0) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Edit",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.Primary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Edit presets",
                        tint = BurstColors.Primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presetSlots.take(3).forEachIndexed { slotIdx, preset ->
                    if (preset == null) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(BurstColors.SurfaceLow.copy(alpha = 0.65f))
                                .border(1.dp, BurstColors.SubtleHairline, RoundedCornerShape(15.dp))
                                .clickable { onOpenPresetsSheet(slotIdx) }
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add preset",
                                tint = BurstColors.Outline,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = " Add",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = BurstColors.Outline
                            )
                        }
                    } else {
                        val isActivePreset =
                            preset.startTimeMinutes == alarms.first() &&
                                preset.count == alarms.size &&
                                preset.intervalMinutes == dialState.intervalMin
                        val bg = if (preset.isPinned) {
                            BurstColors.SecondaryFixed.copy(alpha = 0.50f)
                        } else {
                            BurstColors.SurfaceLow
                        }
                        val borderColor = when {
                            isActivePreset -> BurstColors.Primary
                            preset.isPinned -> BurstColors.SecondaryContainer.copy(alpha = 0.45f)
                            else -> Color.Transparent
                        }
                        val borderWidth = if (isActivePreset) 1.5.dp else 1.dp
                        val displayName = preset.label.ifBlank {
                            PolarDialMath.periodLabel(preset.startTimeMinutes)
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(15.dp))
                                .background(bg)
                                .border(borderWidth, borderColor, RoundedCornerShape(15.dp))
                                .combinedClickable(
                                    onClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onApplyPreset(preset)
                                    },
                                    onLongClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onTogglePinPresetSlot(slotIdx)
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = PolarDialMath.formatTime(preset.startTimeMinutes, is24Hour),
                                    style = TextStyle(
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = if (preset.isPinned) FontWeight.SemiBold else FontWeight.Medium,
                                        fontSize = 14.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (preset.isPinned) BurstColors.OnSecondaryFixed else BurstColors.OnSurface
                                )
                                Icon(
                                    imageVector = if (preset.isPinned) Icons.Rounded.PushPin else Icons.Rounded.Schedule,
                                    contentDescription = if (preset.isPinned) "Pinned" else "Recent",
                                    tint = if (preset.isPinned) BurstColors.Primary else BurstColors.Outline,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = if (preset.count > 1) {
                                    "$displayName · ${preset.count}×${preset.intervalMinutes}m"
                                } else {
                                    "$displayName · 1×"
                                },
                                style = TextStyle(
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (preset.isPinned) BurstColors.OnSecondaryFixedVariant else BurstColors.OnSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTimeEditor) {
        DirectTimeEditDialog(
            initialMinuteOfDay = dialState.startMin,
            title = if (alarms.size > 1) "Edit Burst Start Time" else "Edit Alarm Time",
            onConfirm = { newStartMin ->
                onDialStateChange(dialState.copy(startMin = PolarDialMath.mod1440(newStartMin)))
                showTimeEditor = false
            },
            onDismiss = { showTimeEditor = false }
        )
    }
}
