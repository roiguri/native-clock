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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.R
import com.roiguri.burstalarm.alarm.AlarmPermissionStatus
import com.roiguri.burstalarm.alarm.AlarmVolumeStatus
import com.roiguri.burstalarm.model.BurstPreset
import com.roiguri.burstalarm.model.DialState
import com.roiguri.burstalarm.ui.AdaptiveLayoutMath
import com.roiguri.burstalarm.ui.BurstWindowLayout
import com.roiguri.burstalarm.ui.designsystem.BurstFonts
import com.roiguri.burstalarm.ui.theme.BurstAlarmTheme
import com.roiguri.burstalarm.ui.theme.BurstColors
import com.roiguri.burstalarm.ui.theme.LocalIs24Hour

@OptIn(ExperimentalTextApi::class)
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
    companionPane: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val is24Hour = LocalIs24Hour.current
    var showTimeEditor by rememberSaveable { mutableStateOf(false) }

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

    val expressiveClockFont = BurstFonts.rememberExpressiveClockFont(weight = 640, width = 106f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(BurstColors.Surface)
    ) {
        val windowLayout = AdaptiveLayoutMath.resolveWindowLayout(maxWidth.value, maxHeight.value)
        val isTightLandscape = AdaptiveLayoutMath.isTightLandscape(maxWidth.value)
        val hasPrimaryBanner = permissionStatus.hasMissingPermissions || alarmVolumeStatus.isLow
        val hasBothBanners = hasPrimaryBanner && editingSummary != null

        when (windowLayout) {
            BurstWindowLayout.PORTRAIT_COMPACT,
            BurstWindowLayout.MEDIUM_CENTERED -> {
                val isTinySplitScreen = maxHeight < AdaptiveLayoutMath.COMPACT_HEIGHT_MAX_DP.dp
                val columnModifier = if (windowLayout == BurstWindowLayout.MEDIUM_CENTERED) {
                    Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxSize()
                        .padding(horizontal = 24.dp)
                } else {
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp)
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = if (isTinySplitScreen) {
                            columnModifier.verticalScroll(rememberScrollState())
                        } else {
                            columnModifier
                        },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(6.dp))

                        AlarmsPortraitTopBar(onOpenDialSettings = onOpenDialSettings)

                        Spacer(modifier = Modifier.height(8.dp))

                        ActiveAlarmsStatusPill(
                            activeCount = activeCount,
                            nextAlarmSummary = nextAlarmSummary,
                            onClick = onOpenBurstsSheet
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        AlarmsStatusBanners(
                            permissionStatus = permissionStatus,
                            alarmVolumeStatus = alarmVolumeStatus,
                            editingSummary = editingSummary,
                            compact = false,
                            onFixPermission = onFixPermission,
                            onAdjustAlarmVolume = onAdjustAlarmVolume,
                            onCancelEdit = onCancelEdit
                        )

                        BurstControlsStrip(
                            dayTag = dayTag,
                            alarmCount = alarms.size,
                            maxBurstAlarms = maxBurstAlarms,
                            intervalMin = dialState.intervalMin,
                            tight = false,
                            onAdjustBurstCount = onAdjustBurstCount,
                            onCycleInterval = onCycleInterval
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        HeroTimeReadout(
                            firstMinute = alarms.first(),
                            lastMinute = alarms.last(),
                            isBurst = alarms.size > 1,
                            is24Hour = is24Hour,
                            clockFont = expressiveClockFont,
                            horizontal = false,
                            fontSize = 40.sp,
                            tight = false,
                            onClick = { showTimeEditor = true }
                        )

                        if (isTinySplitScreen) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                PolarDial(
                                    dialState = dialState,
                                    maxBurstAlarms = maxBurstAlarms,
                                    isEditing = editingSummary != null,
                                    armConfirmationText = armConfirmationText,
                                    armFeedbackIsWarning = armFeedbackIsWarning,
                                    onStateChange = onDialStateChange,
                                    onToggleAmPm = onToggleAmPm,
                                    onArmDial = onArmDial,
                                    dialSize = minOf(256.dp, this@BoxWithConstraints.maxWidth - 44.dp).coerceAtLeast(220.dp)
                                )
                            }
                        } else {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val responsiveDialSize = minOf(
                                    352.dp,
                                    maxWidth - 4.dp,
                                    (maxHeight - 4.dp).coerceAtLeast(240.dp)
                                )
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
                        }

                        PresetsStrip(
                            presetSlots = presetSlots,
                            firstMinute = alarms.first(),
                            alarmCount = alarms.size,
                            intervalMin = dialState.intervalMin,
                            is24Hour = is24Hour,
                            compact = false,
                            onApplyPreset = onApplyPreset,
                            onTogglePinPresetSlot = onTogglePinPresetSlot,
                            onOpenPresetsSheet = onOpenPresetsSheet,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }
                }
            }

            BurstWindowLayout.LANDSCAPE_COMPACT,
            BurstWindowLayout.MEDIUM_SPLIT -> {
                val isFoldableSplit = windowLayout == BurstWindowLayout.MEDIUM_SPLIT
                val outerPadH = if (isFoldableSplit) 24.dp else if (isTightLandscape) 12.dp else 18.dp
                val outerPadV = if (isFoldableSplit) 10.dp else 4.dp
                val paneGap = if (isFoldableSplit) 24.dp else if (isTightLandscape) 12.dp else 20.dp
                val usableW = (maxWidth - outerPadH * 2 - paneGap).coerceAtLeast(420.dp)
                val usableH = (maxHeight - outerPadV * 2).coerceAtLeast(220.dp)

                val dialPaneWidth = when {
                    isFoldableSplit -> (usableW * 0.48f).coerceIn(330.dp, 396.dp)
                    isTightLandscape -> (usableW * 0.45f).coerceIn(232.dp, 286.dp)
                    else -> (usableW * 0.44f).coerceIn(304.dp, 352.dp)
                }
                val responsiveDialSize = AdaptiveLayoutMath.computeLandscapeDialSizeDp(
                    paneWidthDp = dialPaneWidth.value,
                    paneHeightDp = usableH.value,
                    isFoldableSplit = isFoldableSplit
                ).dp

                val baseHeroSize = when {
                    isFoldableSplit -> if (is24Hour) 54.sp else 42.sp
                    isTightLandscape -> if (is24Hour) 40.sp else 31.sp
                    else -> if (is24Hour) 50.sp else 38.sp
                }
                val heroSize = if (hasBothBanners && !isFoldableSplit) {
                    (baseHeroSize.value - 7f).sp
                } else {
                    baseHeroSize
                }

                // Option A: Dial Left, occlusion-free controls & presets on right
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = outerPadH, vertical = outerPadV),
                    horizontalArrangement = Arrangement.spacedBy(paneGap, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .width(dialPaneWidth)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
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
                        if (isFoldableSplit) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Drag ring for 5m · Pull outward to sweep burst",
                                fontSize = 11.5.sp,
                                color = BurstColors.Outline,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .then(if (isFoldableSplit) Modifier.widthIn(max = 440.dp) else Modifier)
                            .fillMaxHeight()
                    ) {
                        val paneHeight = maxHeight
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = paneHeight)
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = if (isFoldableSplit) 8.dp else 2.dp),
                            verticalArrangement = if (isFoldableSplit) {
                                Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
                            } else {
                                Arrangement.SpaceBetween
                            }
                        ) {
                            AlarmsMergedLandscapeHeader(
                                activeCount = activeCount,
                                nextAlarmSummary = nextAlarmSummary,
                                tight = isTightLandscape,
                                onOpenBurstsSheet = onOpenBurstsSheet,
                                onOpenDialSettings = onOpenDialSettings
                            )

                            if (hasPrimaryBanner || editingSummary != null) {
                                Column(
                                    modifier = Modifier.padding(vertical = if (isFoldableSplit) 0.dp else 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    AlarmsStatusBanners(
                                        permissionStatus = permissionStatus,
                                        alarmVolumeStatus = alarmVolumeStatus,
                                        editingSummary = editingSummary,
                                        compact = true,
                                        addTrailingSpacer = false,
                                        onFixPermission = onFixPermission,
                                        onAdjustAlarmVolume = onAdjustAlarmVolume,
                                        onCancelEdit = onCancelEdit
                                    )
                                }
                            }

                            Column(
                                verticalArrangement = Arrangement.spacedBy(
                                    if (isFoldableSplit) 12.dp else if (isTightLandscape) 7.dp else 10.dp
                                )
                            ) {
                                HeroTimeReadout(
                                    firstMinute = alarms.first(),
                                    lastMinute = alarms.last(),
                                    isBurst = alarms.size > 1,
                                    is24Hour = is24Hour,
                                    clockFont = expressiveClockFont,
                                    horizontal = true,
                                    fontSize = heroSize,
                                    tight = isTightLandscape,
                                    onClick = { showTimeEditor = true }
                                )

                                BurstControlsStrip(
                                    dayTag = dayTag,
                                    alarmCount = alarms.size,
                                    maxBurstAlarms = maxBurstAlarms,
                                    intervalMin = dialState.intervalMin,
                                    tight = isTightLandscape,
                                    onAdjustBurstCount = onAdjustBurstCount,
                                    onCycleInterval = onCycleInterval
                                )
                            }

                            PresetsStrip(
                                presetSlots = presetSlots,
                                firstMinute = alarms.first(),
                                alarmCount = alarms.size,
                                intervalMin = dialState.intervalMin,
                                is24Hour = is24Hour,
                                compact = !isFoldableSplit,
                                onApplyPreset = onApplyPreset,
                                onTogglePinPresetSlot = onTogglePinPresetSlot,
                                onOpenPresetsSheet = onOpenPresetsSheet,
                                modifier = Modifier.padding(
                                    top = if (isFoldableSplit) 0.dp else 4.dp,
                                    bottom = if (isFoldableSplit) 0.dp else 4.dp
                                )
                            )
                        }
                    }
                }
            }

            BurstWindowLayout.EXPANDED_TWO_PANE -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AlarmsExpandedTopBar(
                        activeCount = activeCount,
                        nextAlarmSummary = nextAlarmSummary,
                        hasInlineCompanion = companionPane != null,
                        permissionStatus = permissionStatus,
                        alarmVolumeStatus = alarmVolumeStatus,
                        onOpenBurstsSheet = onOpenBurstsSheet,
                        onFixPermission = onFixPermission,
                        onAdjustAlarmVolume = onAdjustAlarmVolume,
                        onOpenDialSettings = onOpenDialSettings
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1.3f)
                                .fillMaxHeight()
                                .padding(horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (editingSummary != null) {
                                    EditingAlarmBanner(
                                        editingSummary = editingSummary,
                                        compact = true,
                                        onCancelEdit = onCancelEdit
                                    )
                                }
                                BurstControlsStrip(
                                    dayTag = dayTag,
                                    alarmCount = alarms.size,
                                    maxBurstAlarms = maxBurstAlarms,
                                    intervalMin = dialState.intervalMin,
                                    tight = false,
                                    onAdjustBurstCount = onAdjustBurstCount,
                                    onCycleInterval = onCycleInterval
                                )
                                HeroTimeReadout(
                                    firstMinute = alarms.first(),
                                    lastMinute = alarms.last(),
                                    isBurst = alarms.size > 1,
                                    is24Hour = is24Hour,
                                    clockFont = expressiveClockFont,
                                    horizontal = true,
                                    centeredHorizontal = true,
                                    fontSize = if (is24Hour) 50.sp else 42.sp,
                                    tight = false,
                                    onClick = { showTimeEditor = true }
                                )
                            }

                            BoxWithConstraints(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                val dialSize = minOf(368.dp, maxWidth - 8.dp, maxHeight - 8.dp)
                                    .coerceAtLeast(240.dp)
                                PolarDial(
                                    dialState = dialState,
                                    maxBurstAlarms = maxBurstAlarms,
                                    isEditing = editingSummary != null,
                                    armConfirmationText = armConfirmationText,
                                    armFeedbackIsWarning = armFeedbackIsWarning,
                                    onStateChange = onDialStateChange,
                                    onToggleAmPm = onToggleAmPm,
                                    onArmDial = onArmDial,
                                    dialSize = dialSize
                                )
                            }

                            PresetsStrip(
                                presetSlots = presetSlots,
                                firstMinute = alarms.first(),
                                alarmCount = alarms.size,
                                intervalMin = dialState.intervalMin,
                                is24Hour = is24Hour,
                                compact = false,
                                onApplyPreset = onApplyPreset,
                                onTogglePinPresetSlot = onTogglePinPresetSlot,
                                onOpenPresetsSheet = onOpenPresetsSheet,
                                modifier = Modifier
                                    .widthIn(max = 480.dp)
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp)
                            )
                        }

                        if (companionPane != null) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .widthIn(min = 340.dp, max = 440.dp)
                                    .fillMaxHeight()
                            ) {
                                companionPane()
                            }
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

@Composable
private fun AlarmsPortraitTopBar(
    onOpenDialSettings: () -> Unit
) {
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

        SettingsIconButton(onClick = onOpenDialSettings, compact = false)
    }
}

@Composable
private fun AlarmsMergedLandscapeHeader(
    activeCount: Int,
    nextAlarmSummary: String,
    tight: Boolean,
    onOpenBurstsSheet: () -> Unit,
    onOpenDialSettings: () -> Unit
) {
    val compactSummary = remember(nextAlarmSummary) {
        nextAlarmSummary.replace(" · in ", " · ")
    }
    val badgeColor = if (activeCount > 0) BurstColors.Primary else BurstColors.OnSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 38.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(BurstColors.SecondaryFixed.copy(alpha = 0.48f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Alarm,
                    contentDescription = null,
                    tint = BurstColors.Primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = if (tight) "Burst" else "Burst Alarm",
                fontSize = if (tight) 15.5.sp else 17.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.35).sp,
                color = BurstColors.OnSurface,
                maxLines = 1,
                softWrap = false
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .shadow(1.dp, CircleShape, ambientColor = Color(0x0D1A1C1B))
                    .clip(CircleShape)
                    .background(BurstColors.SurfaceLow)
                    .border(1.dp, BurstColors.SubtleHairline, CircleShape)
                    .clickable(onClick = onOpenBurstsSheet)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.5.dp)
                        .clip(CircleShape)
                        .background(if (activeCount > 0) BurstColors.Primary else BurstColors.SurfaceDim)
                )
                if (!tight && activeCount > 0) {
                    Text(
                        text = compactSummary,
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = BurstColors.OnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "·",
                        fontSize = 11.sp,
                        color = BurstColors.OutlineVariant
                    )
                }
                Text(
                    text = "$activeCount armed",
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = badgeColor,
                    maxLines = 1,
                    softWrap = false
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open active bursts",
                    tint = badgeColor,
                    modifier = Modifier.size(14.dp)
                )
            }

            SettingsIconButton(onClick = onOpenDialSettings, compact = true)
        }
    }
}

@Composable
private fun AlarmsExpandedTopBar(
    activeCount: Int,
    nextAlarmSummary: String,
    hasInlineCompanion: Boolean,
    permissionStatus: AlarmPermissionStatus,
    alarmVolumeStatus: AlarmVolumeStatus,
    onOpenBurstsSheet: () -> Unit,
    onFixPermission: () -> Unit,
    onAdjustAlarmVolume: () -> Unit,
    onOpenDialSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(BurstColors.SecondaryFixed.copy(alpha = 0.48f)),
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

            val chipModifier = Modifier
                .clip(CircleShape)
                .background(BurstColors.SurfaceLow)
                .border(1.dp, BurstColors.SubtleHairline, CircleShape)
                .then(
                    if (hasInlineCompanion) Modifier else Modifier.clickable(onClick = onOpenBurstsSheet)
                )
                .padding(horizontal = 12.dp, vertical = 6.dp)

            Row(
                modifier = chipModifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (activeCount > 0) BurstColors.Primary else BurstColors.SurfaceDim)
                )
                Text(
                    text = if (activeCount > 0) "Next: $nextAlarmSummary" else nextAlarmSummary,
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = BurstColors.OnSurface,
                    maxLines = 1
                )
                if (!hasInlineCompanion) {
                    val badgeColor = if (activeCount > 0) BurstColors.Primary else BurstColors.OnSurfaceVariant
                    Text(
                        text = "· $activeCount armed",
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
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (permissionStatus.hasMissingPermissions) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(BurstColors.PrimaryFixed.copy(alpha = 0.62f))
                        .border(1.dp, BurstColors.Primary.copy(alpha = 0.28f), CircleShape)
                        .clickable(onClick = onFixPermission)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = BurstColors.Primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${permissionStatus.headline} · Allow",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.OnPrimaryFixed,
                        maxLines = 1
                    )
                }
            } else if (alarmVolumeStatus.isLow) {
                val isMuted = alarmVolumeStatus.isMuted
                val accent = if (isMuted) BurstColors.Primary else BurstColors.Secondary
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            (if (isMuted) BurstColors.PrimaryFixed else BurstColors.SecondaryFixed)
                                .copy(alpha = 0.62f)
                        )
                        .border(1.dp, accent.copy(alpha = 0.28f), CircleShape)
                        .clickable(onClick = onAdjustAlarmVolume)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeDown,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${alarmVolumeStatus.headline} · Raise",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isMuted) BurstColors.OnPrimaryFixed else BurstColors.OnSecondaryFixed,
                        maxLines = 1
                    )
                }
            }

            SettingsIconButton(onClick = onOpenDialSettings, compact = false)
        }
    }
}

@Composable
private fun SettingsIconButton(
    onClick: () -> Unit,
    compact: Boolean
) {
    Box(
        modifier = Modifier
            .size(if (compact) 38.dp else 48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 32.dp else 36.dp)
                .clip(CircleShape)
                .background(BurstColors.SurfaceLow),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "Dial settings",
                tint = BurstColors.OnSurfaceVariant,
                modifier = Modifier.size(if (compact) 16.dp else 18.dp)
            )
        }
    }
}

@Composable
private fun ActiveAlarmsStatusPill(
    activeCount: Int,
    nextAlarmSummary: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.5.dp, CircleShape, ambientColor = Color(0x0D1A1C1B))
            .clip(CircleShape)
            .background(BurstColors.SurfaceLow)
            .border(1.dp, BurstColors.SubtleHairline, CircleShape)
            .clickable(onClick = onClick)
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
}

@Composable
private fun AlarmsStatusBanners(
    permissionStatus: AlarmPermissionStatus,
    alarmVolumeStatus: AlarmVolumeStatus,
    editingSummary: String?,
    compact: Boolean,
    addTrailingSpacer: Boolean = true,
    onFixPermission: () -> Unit,
    onAdjustAlarmVolume: () -> Unit,
    onCancelEdit: () -> Unit
) {
    if (permissionStatus.hasMissingPermissions) {
        if (compact) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(BurstColors.PrimaryFixed.copy(alpha = 0.62f))
                    .border(1.dp, BurstColors.Primary.copy(alpha = 0.28f), CircleShape)
                    .clickable(onClick = onFixPermission)
                    .padding(start = 11.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = BurstColors.Primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = permissionStatus.headline,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BurstColors.OnPrimaryFixed,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(BurstColors.Primary)
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Allow",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        } else {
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
        }
        if (addTrailingSpacer) Spacer(modifier = Modifier.height(8.dp))
    } else if (alarmVolumeStatus.isLow) {
        val isMuted = alarmVolumeStatus.isMuted
        val bannerBg = if (isMuted) {
            BurstColors.PrimaryFixed.copy(alpha = if (compact) 0.62f else 0.55f)
        } else {
            BurstColors.SecondaryFixed.copy(alpha = if (compact) 0.62f else 0.55f)
        }
        val bannerBorder = if (isMuted) {
            BurstColors.Primary.copy(alpha = 0.28f)
        } else {
            BurstColors.Secondary.copy(alpha = 0.28f)
        }
        val accentColor = if (isMuted) BurstColors.Primary else BurstColors.Secondary
        val titleColor = if (isMuted) BurstColors.OnPrimaryFixed else BurstColors.OnSecondaryFixed
        val bodyColor = if (isMuted) BurstColors.OnPrimaryFixedVariant else BurstColors.OnSecondaryFixedVariant

        if (compact) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(bannerBg)
                    .border(1.dp, bannerBorder, CircleShape)
                    .clickable(onClick = onAdjustAlarmVolume)
                    .padding(start = 11.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeDown,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = alarmVolumeStatus.headline,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accentColor)
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Raise",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        } else {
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
        }
        if (addTrailingSpacer) Spacer(modifier = Modifier.height(8.dp))
    }

    if (editingSummary != null) {
        EditingAlarmBanner(
            editingSummary = editingSummary,
            compact = compact,
            onCancelEdit = onCancelEdit
        )
        if (addTrailingSpacer) Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun EditingAlarmBanner(
    editingSummary: String,
    compact: Boolean,
    onCancelEdit: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(BurstColors.TertiaryFixed.copy(alpha = 0.45f))
            .border(1.dp, BurstColors.Tertiary.copy(alpha = 0.25f), CircleShape)
            .padding(
                start = if (compact) 11.dp else 14.dp,
                end = if (compact) 6.dp else 8.dp,
                top = if (compact) 4.dp else 6.dp,
                bottom = if (compact) 4.dp else 6.dp
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = null,
                tint = BurstColors.Tertiary,
                modifier = Modifier.size(if (compact) 13.dp else 15.dp)
            )
            Text(
                text = "Editing $editingSummary",
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (compact) 11.sp else 12.sp,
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
                .background(BurstColors.SurfaceLowest.copy(alpha = 0.85f))
                .clickable(onClick = onCancelEdit)
                .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 3.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Cancel editing",
                tint = BurstColors.OnTertiaryFixedVariant,
                modifier = Modifier.size(if (compact) 12.dp else 13.dp)
            )
            Text(
                text = "Cancel",
                fontSize = if (compact) 10.5.sp else 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = BurstColors.OnTertiaryFixedVariant
            )
        }
    }
}

@Composable
private fun BurstControlsStrip(
    dayTag: String,
    alarmCount: Int,
    maxBurstAlarms: Int,
    intervalMin: Int,
    tight: Boolean,
    onAdjustBurstCount: (Int) -> Unit,
    onCycleInterval: () -> Unit
) {
    val view = LocalView.current
    val isBurst = alarmCount > 1

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.5.dp, CircleShape, ambientColor = Color(0x0D1A1C1B))
            .clip(CircleShape)
            .background(BurstColors.SurfaceLowest)
            .border(1.dp, BurstColors.SubtleHairline, CircleShape)
            .padding(
                horizontal = if (tight) 8.dp else 12.dp,
                vertical = if (tight) 4.dp else 6.dp
            )
    ) {
        Text(
            text = dayTag,
            fontSize = if (tight) 11.sp else 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = BurstColors.OnSurface,
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 3.dp)
        )

        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .clip(CircleShape)
                .background(BurstColors.SurfaceLow)
                .padding(horizontal = 3.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (tight) 3.dp else 5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (tight) 25.dp else 28.dp)
                    .clip(CircleShape)
                    .background(if (alarmCount > 1) BurstColors.SurfaceHigh else Color.Transparent)
                    .clickable(enabled = alarmCount > 1) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onAdjustBurstCount(-1)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Fewer alarms",
                    tint = if (alarmCount > 1) BurstColors.OnSurface else BurstColors.Outline.copy(alpha = 0.4f),
                    modifier = Modifier.size(if (tight) 13.dp else 14.dp)
                )
            }
            Text(
                text = if (isBurst) "$alarmCount alarms" else "1 alarm",
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (tight) 11.sp else 12.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = BurstColors.OnSurface,
                maxLines = 1,
                softWrap = false
            )
            Box(
                modifier = Modifier
                    .size(if (tight) 25.dp else 28.dp)
                    .clip(CircleShape)
                    .background(if (alarmCount < maxBurstAlarms) BurstColors.SurfaceHigh else Color.Transparent)
                    .clickable(enabled = alarmCount < maxBurstAlarms) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onAdjustBurstCount(1)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "More alarms",
                    tint = if (alarmCount < maxBurstAlarms) BurstColors.OnSurface else BurstColors.Outline.copy(alpha = 0.4f),
                    modifier = Modifier.size(if (tight) 13.dp else 14.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .clip(CircleShape)
                .background(
                    BurstColors.SecondaryFixed.copy(alpha = if (isBurst) 0.55f else 0.25f)
                )
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onCycleInterval()
                }
                .padding(
                    horizontal = if (tight) 7.dp else 10.dp,
                    vertical = if (tight) 5.dp else 6.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (tight) 2.dp else 3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Timelapse,
                contentDescription = "Cycle interval",
                tint = BurstColors.Secondary.copy(alpha = if (isBurst) 1f else 0.55f),
                modifier = Modifier.size(if (tight) 12.dp else 13.dp)
            )
            Text(
                text = if (tight) "${intervalMin}m" else "Every ${intervalMin}m",
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (tight) 10.5.sp else 11.5.sp,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                softWrap = false,
                color = BurstColors.OnSecondaryFixed.copy(alpha = if (isBurst) 1f else 0.55f)
            )
            Icon(
                imageVector = Icons.Rounded.UnfoldMore,
                contentDescription = null,
                tint = BurstColors.Secondary.copy(alpha = if (isBurst) 0.85f else 0.45f),
                modifier = Modifier.size(if (tight) 11.dp else 12.dp)
            )
        }
    }
}

@Composable
private fun HeroTimeReadout(
    firstMinute: Int,
    lastMinute: Int,
    isBurst: Boolean,
    is24Hour: Boolean,
    clockFont: FontFamily,
    horizontal: Boolean,
    fontSize: TextUnit,
    tight: Boolean,
    centeredHorizontal: Boolean = false,
    onClick: () -> Unit
) {
    val noFontPad = remember { PlatformTextStyle(includeFontPadding = false) }
    val endTimeAlpha by animateFloatAsState(
        targetValue = if (isBurst) 1f else 0f,
        animationSpec = tween(160),
        label = "endTimeAlpha"
    )

    if (horizontal) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = if (centeredHorizontal) 8.dp else 4.dp, vertical = 2.dp),
            horizontalArrangement = if (centeredHorizontal) Arrangement.Center else Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(if (tight) 6.dp else 10.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Text(
                    text = PolarDialMath.formatTime(firstMinute, is24Hour),
                    style = TextStyle(
                        fontFamily = clockFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = fontSize,
                        lineHeight = fontSize * 1.02f,
                        letterSpacing = (-1.1).sp,
                        fontFeatureSettings = "tnum",
                        platformStyle = noFontPad
                    ),
                    color = BurstColors.OnSurface,
                    maxLines = 1,
                    softWrap = false
                )
                Row(
                    modifier = Modifier
                        .alpha(endTimeAlpha)
                        .padding(bottom = if (tight) 4.dp else 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "until",
                        tint = BurstColors.OnSurfaceVariant,
                        modifier = Modifier.size(if (tight) 12.dp else 14.dp)
                    )
                    Text(
                        text = PolarDialMath.formatTime(lastMinute, is24Hour),
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Medium,
                            fontSize = if (tight) 12.sp else 14.5.sp,
                            fontFeatureSettings = "tnum",
                            platformStyle = noFontPad
                        ),
                        color = BurstColors.OnSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (!centeredHorizontal) {
                Row(
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .clip(CircleShape)
                        .background(BurstColors.SurfaceLow)
                        .padding(
                            horizontal = if (tight) 7.dp else 9.dp,
                            vertical = 4.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit alarm time",
                        tint = BurstColors.Outline,
                        modifier = Modifier.size(11.5.dp)
                    )
                    if (!tight) {
                        Text(
                            text = "Edit",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = BurstColors.Outline,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = PolarDialMath.formatTime(firstMinute, is24Hour),
                    style = TextStyle(
                        fontFamily = clockFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = fontSize,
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
                        text = PolarDialMath.formatTime(lastMinute, is24Hour),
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
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PresetsStrip(
    presetSlots: List<BurstPreset?>,
    firstMinute: Int,
    alarmCount: Int,
    intervalMin: Int,
    is24Hour: Boolean,
    compact: Boolean,
    onApplyPreset: (BurstPreset) -> Unit,
    onTogglePinPresetSlot: (Int) -> Unit,
    onOpenPresetsSheet: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp)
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
                fontSize = if (compact) 10.sp else 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.9.sp,
                color = BurstColors.OnSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .then(if (compact) Modifier else Modifier.minimumInteractiveComponentSize())
                    .clip(CircleShape)
                    .clickable { onOpenPresetsSheet(0) }
                    .padding(horizontal = 8.dp, vertical = if (compact) 2.dp else 4.dp),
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
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
        ) {
            presetSlots.take(3).forEachIndexed { slotIdx, preset ->
                if (preset == null) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(if (compact) 44.dp else 48.dp)
                            .clip(RoundedCornerShape(if (compact) 14.dp else 15.dp))
                            .background(BurstColors.SurfaceLow.copy(alpha = 0.65f))
                            .border(
                                1.dp,
                                BurstColors.SubtleHairline,
                                RoundedCornerShape(if (compact) 14.dp else 15.dp)
                            )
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
                        preset.startTimeMinutes == firstMinute &&
                            preset.count == alarmCount &&
                            preset.intervalMinutes == intervalMin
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
                    val timeFontSize = when {
                        compact && !is24Hour -> 11.sp
                        compact -> 12.5.sp
                        !is24Hour -> 12.5.sp
                        else -> 14.sp
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(if (compact) 14.dp else 15.dp))
                            .background(bg)
                            .border(
                                borderWidth,
                                borderColor,
                                RoundedCornerShape(if (compact) 14.dp else 15.dp)
                            )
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
                            .padding(
                                horizontal = if (compact) 8.dp else 10.dp,
                                vertical = if (compact) 6.dp else 7.dp
                            ),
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
                                    fontSize = timeFontSize,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (preset.isPinned) BurstColors.OnSecondaryFixed else BurstColors.OnSurface,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                imageVector = if (preset.isPinned) Icons.Rounded.PushPin else Icons.Rounded.Schedule,
                                contentDescription = if (preset.isPinned) "Pinned" else "Recent",
                                tint = if (preset.isPinned) BurstColors.Primary else BurstColors.Outline,
                                modifier = Modifier.size(if (compact) 11.dp else 12.dp)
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
                                fontSize = if (compact) 10.sp else 11.sp,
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

@Preview(showBackground = true, widthDp = 844, heightDp = 390, name = "Phone Landscape")
@Preview(showBackground = true, widthDp = 667, heightDp = 360, name = "Small Phone Landscape")
@Preview(showBackground = true, widthDp = 841, heightDp = 673, name = "Foldable Landscape")
@Composable
private fun AlarmsScreenLandscapePreview() {
    BurstAlarmTheme(darkTheme = false, is24Hour = true) {
        AlarmsScreen(
            dialState = DialState(startMin = 420, durationMin = 20, intervalMin = 5),
            maxBurstAlarms = 10,
            armConfirmationText = null,
            armFeedbackIsWarning = false,
            nowMinuteOfDay = 36,
            activeCount = 2,
            nextAlarmSummary = "07:00 · in 6h 24m",
            permissionStatus = AlarmPermissionStatus(
                notificationsGranted = true,
                exactAlarmGranted = true,
                fullScreenIntentGranted = true
            ),
            onFixPermission = {},
            presetSlots = listOf(
                BurstPreset(420, 5, 5, isPinned = true, label = "Morning"),
                BurstPreset(390, 6, 3, isPinned = false),
                BurstPreset(480, 3, 10, isPinned = false)
            ),
            onDialStateChange = {},
            onToggleAmPm = {},
            onCycleInterval = {},
            onAdjustBurstCount = {},
            onNudgeStart = {},
            onArmDial = {},
            onApplyPreset = {},
            onTogglePinPresetSlot = {},
            onOpenPresetsSheet = {},
            onOpenBurstsSheet = {},
            onOpenDialSettings = {}
        )
    }
}
