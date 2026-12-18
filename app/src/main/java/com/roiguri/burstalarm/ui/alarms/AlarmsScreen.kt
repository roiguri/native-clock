package com.roiguri.burstalarm.ui.alarms

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.alarm.AlarmPermissionStatus
import com.roiguri.burstalarm.alarm.AlarmVolumeStatus
import com.roiguri.burstalarm.model.BurstPreset
import com.roiguri.burstalarm.model.DialState
import com.roiguri.burstalarm.ui.AdaptiveLayoutMath
import com.roiguri.burstalarm.ui.AdaptiveWideModalDialog
import com.roiguri.burstalarm.ui.BurstWindowLayout
import com.roiguri.burstalarm.ui.designsystem.BurstFonts
import com.roiguri.burstalarm.ui.designsystem.BurstModalBottomSheet
import com.roiguri.burstalarm.ui.designsystem.BurstSheetHeader
import com.roiguri.burstalarm.ui.designsystem.BurstTokens
import com.roiguri.burstalarm.ui.designsystem.rememberAntiBounceSheetNestedScroll
import com.roiguri.burstalarm.ui.rememberUseLandscapeModalLayout
import com.roiguri.burstalarm.ui.theme.BurstAlarmTheme
import com.roiguri.burstalarm.ui.theme.BurstColors
import com.roiguri.burstalarm.ui.theme.LocalIs24Hour
import java.util.Calendar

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
    armedPresetKeys: Set<String> = emptySet(),
    presetPulseKey: Int = 0,
    onDialStateChange: (DialState) -> Unit,
    onToggleAmPm: () -> Unit,
    onCycleInterval: () -> Unit,
    onAdjustBurstCount: (Int) -> Unit,
    onArmDial: () -> Unit,
    onApplyPreset: (BurstPreset) -> Unit,
    onTogglePinPresetSlot: (Int) -> Unit,
    onOpenPresetsSheet: (Int) -> Unit,
    onOpenBurstsSheet: () -> Unit,
    companionPane: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val is24Hour = LocalIs24Hour.current
    var showTimeEditor by rememberSaveable { mutableStateOf(false) }
    var showScheduleSheet by rememberSaveable { mutableStateOf(false) }

    val alarms = remember(dialState.startMin, dialState.durationMin, dialState.intervalMin) {
        PolarDialMath.computeClusterAlarms(
            dialState.startMin,
            dialState.durationMin,
            dialState.intervalMin
        )
    }

    val isPmStart = PolarDialMath.mod1440(alarms.first()) >= 720
    val dayTag = remember(dialState.repeatDays, alarms.first(), nowMinuteOfDay) {
        PolarDialMath.formatRepeatSummary(dialState.repeatDays, alarms.first(), nowMinuteOfDay)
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
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Alarms",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.4).sp,
                                color = BurstColors.OnSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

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
                            hasCustomSchedule = dialState.repeatDays.isNotEmpty() || dialState.label.isNotBlank(),
                            alarmCount = alarms.size,
                            maxBurstAlarms = maxBurstAlarms,
                            intervalMin = dialState.intervalMin,
                            tight = false,
                            onOpenSchedule = { showScheduleSheet = true },
                            onAdjustBurstCount = onAdjustBurstCount,
                            onCycleInterval = onCycleInterval
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        HeroTimeReadout(
                            firstMinute = alarms.first(),
                            lastMinute = alarms.last(),
                            isBurst = alarms.size > 1,
                            isPmStart = isPmStart,
                            is24Hour = is24Hour,
                            label = dialState.label,
                            clockFont = expressiveClockFont,
                            horizontal = false,
                            fontSize = 40.sp,
                            tight = false,
                            onToggleAmPm = onToggleAmPm,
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
                                    presetPulseKey = presetPulseKey,
                                    onStateChange = onDialStateChange,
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
                                    (maxHeight - 4.dp).coerceAtLeast(232.dp)
                                )
                                PolarDial(
                                    dialState = dialState,
                                    maxBurstAlarms = maxBurstAlarms,
                                    isEditing = editingSummary != null,
                                    armConfirmationText = armConfirmationText,
                                    armFeedbackIsWarning = armFeedbackIsWarning,
                                    presetPulseKey = presetPulseKey,
                                    onStateChange = onDialStateChange,
                                    onArmDial = onArmDial,
                                    dialSize = responsiveDialSize
                                )
                            }
                        }

                        PresetsStrip(
                            presetSlots = presetSlots,
                            armedPresetKeys = armedPresetKeys,
                            firstMinute = alarms.first(),
                            alarmCount = alarms.size,
                            intervalMin = dialState.intervalMin,
                            is24Hour = is24Hour,
                            compact = false,
                            onApplyPreset = onApplyPreset,
                            onTogglePinPresetSlot = onTogglePinPresetSlot,
                            onOpenPresetsSheet = onOpenPresetsSheet,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        ActiveAlarmsStatusPill(
                            activeCount = activeCount,
                            nextAlarmSummary = nextAlarmSummary,
                            opensUpward = true,
                            onClick = onOpenBurstsSheet,
                            modifier = Modifier.padding(bottom = 10.dp)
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
                            presetPulseKey = presetPulseKey,
                            onStateChange = onDialStateChange,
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
                            Text(
                                text = "Alarms",
                                fontSize = if (isTightLandscape) 18.sp else 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.4).sp,
                                color = BurstColors.OnSurface,
                                maxLines = 1,
                                softWrap = false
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
                                    isPmStart = isPmStart,
                                    is24Hour = is24Hour,
                                    label = dialState.label,
                                    clockFont = expressiveClockFont,
                                    horizontal = true,
                                    fontSize = heroSize,
                                    tight = isTightLandscape,
                                    onToggleAmPm = onToggleAmPm,
                                    onClick = { showTimeEditor = true }
                                )

                                BurstControlsStrip(
                                    dayTag = dayTag,
                                    hasCustomSchedule = dialState.repeatDays.isNotEmpty() || dialState.label.isNotBlank(),
                                    alarmCount = alarms.size,
                                    maxBurstAlarms = maxBurstAlarms,
                                    intervalMin = dialState.intervalMin,
                                    tight = isTightLandscape,
                                    onOpenSchedule = { showScheduleSheet = true },
                                    onAdjustBurstCount = onAdjustBurstCount,
                                    onCycleInterval = onCycleInterval
                                )
                            }

                            Column(
                                verticalArrangement = Arrangement.spacedBy(if (isFoldableSplit) 10.dp else 6.dp),
                                modifier = Modifier.padding(
                                    top = if (isFoldableSplit) 0.dp else 4.dp,
                                    bottom = if (isFoldableSplit) 0.dp else 2.dp
                                )
                            ) {
                                PresetsStrip(
                                    presetSlots = presetSlots,
                                    armedPresetKeys = armedPresetKeys,
                                    firstMinute = alarms.first(),
                                    alarmCount = alarms.size,
                                    intervalMin = dialState.intervalMin,
                                    is24Hour = is24Hour,
                                    compact = !isFoldableSplit,
                                    onApplyPreset = onApplyPreset,
                                    onTogglePinPresetSlot = onTogglePinPresetSlot,
                                    onOpenPresetsSheet = onOpenPresetsSheet
                                )

                                ActiveAlarmsStatusPill(
                                    activeCount = activeCount,
                                    nextAlarmSummary = nextAlarmSummary,
                                    opensUpward = false,
                                    compact = !isFoldableSplit,
                                    onClick = onOpenBurstsSheet
                                )
                            }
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
                        onAdjustAlarmVolume = onAdjustAlarmVolume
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
                                    hasCustomSchedule = dialState.repeatDays.isNotEmpty() || dialState.label.isNotBlank(),
                                    alarmCount = alarms.size,
                                    maxBurstAlarms = maxBurstAlarms,
                                    intervalMin = dialState.intervalMin,
                                    tight = false,
                                    onOpenSchedule = { showScheduleSheet = true },
                                    onAdjustBurstCount = onAdjustBurstCount,
                                    onCycleInterval = onCycleInterval
                                )
                                HeroTimeReadout(
                                    firstMinute = alarms.first(),
                                    lastMinute = alarms.last(),
                                    isBurst = alarms.size > 1,
                                    isPmStart = isPmStart,
                                    is24Hour = is24Hour,
                                    label = dialState.label,
                                    clockFont = expressiveClockFont,
                                    horizontal = true,
                                    centeredHorizontal = true,
                                    fontSize = if (is24Hour) 50.sp else 42.sp,
                                    tight = false,
                                    onToggleAmPm = onToggleAmPm,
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
                                    presetPulseKey = presetPulseKey,
                                    onStateChange = onDialStateChange,
                                    onArmDial = onArmDial,
                                    dialSize = dialSize
                                )
                            }

                            PresetsStrip(
                                presetSlots = presetSlots,
                                armedPresetKeys = armedPresetKeys,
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

    if (showScheduleSheet) {
        DialScheduleSheet(
            repeatDays = dialState.repeatDays,
            label = dialState.label,
            firstMinute = alarms.first(),
            nowMinuteOfDay = nowMinuteOfDay,
            onRepeatDaysChange = { nextDays ->
                onDialStateChange(dialState.copy(repeatDays = nextDays))
            },
            onLabelChange = { nextLabel ->
                onDialStateChange(dialState.copy(label = nextLabel))
            },
            onDismiss = { showScheduleSheet = false }
        )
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
    onAdjustAlarmVolume: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Alarms",
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.4).sp,
                color = BurstColors.OnSurface
            )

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
        }
    }
}

@Composable
private fun ActiveAlarmsStatusPill(
    activeCount: Int,
    nextAlarmSummary: String,
    opensUpward: Boolean = true,
    compact: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shadowColor = BurstColors.OnSurface.copy(alpha = 0.08f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(1.5.dp, CircleShape, ambientColor = shadowColor)
            .clip(CircleShape)
            .background(BurstColors.SurfaceLow)
            .border(1.dp, BurstColors.SubtleHairline, CircleShape)
            .clickable(
                role = Role.Button,
                onClickLabel = "Open active alarms",
                onClick = onClick
            )
            .padding(
                horizontal = if (compact) 12.dp else 14.dp,
                vertical = if (compact) 8.dp else 11.dp
            ),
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
                    fontSize = if (compact) 11.5.sp else 12.5.sp,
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
                    fontSize = if (compact) 11.sp else 12.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = badgeColor
            )
            Icon(
                imageVector = if (opensUpward) {
                    Icons.Rounded.KeyboardArrowUp
                } else {
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight
                },
                contentDescription = "Open active bursts",
                tint = badgeColor,
                modifier = Modifier.size(if (compact) 15.dp else 17.dp)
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
        val onAccentColor = if (isMuted) BurstColors.OnPrimary else BurstColors.OnSecondary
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
                        color = onAccentColor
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
                        color = onAccentColor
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
    hasCustomSchedule: Boolean,
    alarmCount: Int,
    maxBurstAlarms: Int,
    intervalMin: Int,
    tight: Boolean,
    onOpenSchedule: () -> Unit,
    onAdjustBurstCount: (Int) -> Unit,
    onCycleInterval: () -> Unit
) {
    val view = LocalView.current
    val isBurst = alarmCount > 1
    val shadowColor = BurstColors.OnSurface.copy(alpha = 0.08f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.5.dp, CircleShape, ambientColor = shadowColor)
            .clip(CircleShape)
            .background(BurstColors.SurfaceLowest)
            .border(1.dp, BurstColors.SubtleHairline, CircleShape)
            .padding(
                horizontal = if (tight) 6.dp else 8.dp,
                vertical = if (tight) 4.dp else 6.dp
            )
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(if (tight) 78.dp else 90.dp)
                .clip(CircleShape)
                .background(
                    if (hasCustomSchedule) {
                        BurstColors.PrimaryFixed.copy(alpha = 0.55f)
                    } else {
                        BurstColors.SurfaceLow
                    }
                )
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Set repeat days and label"
                ) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onOpenSchedule()
                }
                .padding(
                    horizontal = if (tight) 6.dp else 8.dp,
                    vertical = if (tight) 5.dp else 6.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = dayTag,
                fontSize = if (tight) 10.5.sp else 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (hasCustomSchedule) BurstColors.OnPrimaryFixed else BurstColors.OnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Edit repeat and label",
                tint = if (hasCustomSchedule) BurstColors.OnPrimaryFixedVariant else BurstColors.OnSurfaceVariant,
                modifier = Modifier.size(if (tight) 13.dp else 14.dp)
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .clip(CircleShape)
                .background(BurstColors.SurfaceLow)
                .padding(horizontal = 3.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (tight) 2.dp else 3.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(
                        width = if (tight) 30.dp else 34.dp,
                        height = if (tight) 30.dp else 34.dp
                    )
                    .clip(CircleShape)
                    .clickable(enabled = alarmCount > 1) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onAdjustBurstCount(-1)
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(if (tight) 24.dp else 28.dp)
                        .clip(CircleShape)
                        .background(if (alarmCount > 1) BurstColors.SurfaceHigh else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Fewer alarms",
                        tint = if (alarmCount > 1) BurstColors.OnSurface else BurstColors.Outline.copy(alpha = 0.4f),
                        modifier = Modifier.size(if (tight) 13.dp else 14.dp)
                    )
                }
            }
            Text(
                text = if (isBurst) "$alarmCount alarms" else "1 alarm",
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (tight) 10.5.sp else 11.5.sp,
                    fontFeatureSettings = "tnum"
                ),
                textAlign = TextAlign.Center,
                color = BurstColors.OnSurface,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.width(if (tight) 52.dp else 60.dp)
            )
            Box(
                modifier = Modifier
                    .size(
                        width = if (tight) 30.dp else 34.dp,
                        height = if (tight) 30.dp else 34.dp
                    )
                    .clip(CircleShape)
                    .clickable(enabled = alarmCount < maxBurstAlarms) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onAdjustBurstCount(1)
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(if (tight) 24.dp else 28.dp)
                        .clip(CircleShape)
                        .background(if (alarmCount < maxBurstAlarms) BurstColors.SurfaceHigh else Color.Transparent),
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
        }

        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(if (tight) 56.dp else 86.dp)
                .clip(CircleShape)
                .background(
                    BurstColors.SecondaryFixed.copy(alpha = if (isBurst) 0.55f else 0.25f)
                )
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onCycleInterval()
                }
                .padding(
                    horizontal = if (tight) 5.dp else 7.dp,
                    vertical = if (tight) 5.dp else 6.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = Icons.Rounded.Timelapse,
                contentDescription = "Cycle interval",
                tint = BurstColors.Secondary.copy(alpha = if (isBurst) 1f else 0.55f),
                modifier = Modifier.size(if (tight) 11.dp else 12.5.dp)
            )
            Text(
                text = if (tight) "${intervalMin}m" else "Every ${intervalMin}m",
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (tight) 10.sp else 11.sp,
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
                modifier = Modifier.size(if (tight) 10.5.dp else 11.5.dp)
            )
        }
    }
}

@Composable
private fun HalfDayPillToggle(
    isPmStart: Boolean,
    is24Hour: Boolean,
    compact: Boolean,
    onToggleAmPm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val noFontPad = remember { PlatformTextStyle(includeFontPadding = false) }
    val firstHalfLabel = if (is24Hour) "00–11" else "AM"
    val secondHalfLabel = if (is24Hour) "12–23" else "PM"

    val segmentWidth = when {
        compact && is24Hour -> 44.dp
        compact -> 36.dp
        is24Hour -> 52.dp
        else -> 44.dp
    }
    val segmentHeight = if (compact) 26.dp else 30.dp
    val segmentGap = 2.dp
    val animatedIndex by animateFloatAsState(
        targetValue = if (isPmStart) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "halfDayIndicator"
    )

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(BurstColors.SurfaceLow)
            .border(1.dp, BurstColors.SubtleHairline, CircleShape)
            .padding(3.dp)
    ) {
        // Sliding active pill
        Box(
            modifier = Modifier
                .width(segmentWidth)
                .height(segmentHeight)
                .graphicsLayer {
                    translationX = animatedIndex * (segmentWidth + segmentGap).toPx()
                }
                .clip(CircleShape)
                .background(BurstColors.Primary)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(segmentGap)
        ) {
            listOf(false to firstHalfLabel, true to secondHalfLabel).forEach { (pmFlag, text) ->
                val selected = isPmStart == pmFlag
                val labelColor by animateColorAsState(
                    targetValue = if (selected) BurstColors.OnPrimary else BurstColors.OnSurfaceVariant,
                    animationSpec = tween(160),
                    label = "halfDayText"
                )
                Box(
                    modifier = Modifier
                        .width(segmentWidth)
                        .height(segmentHeight)
                        .clip(CircleShape)
                        .selectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = {
                                if (!selected) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onToggleAmPm()
                                }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = text,
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = when {
                                compact && is24Hour -> 10.5.sp
                                is24Hour -> 11.5.sp
                                compact -> 11.5.sp
                                else -> 12.5.sp
                            },
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp,
                            fontFeatureSettings = "tnum",
                            platformStyle = noFontPad
                        ),
                        maxLines = 1,
                        softWrap = false,
                        color = labelColor
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroTimeReadout(
    firstMinute: Int,
    lastMinute: Int,
    isBurst: Boolean,
    isPmStart: Boolean,
    is24Hour: Boolean,
    label: String,
    clockFont: FontFamily,
    horizontal: Boolean,
    fontSize: TextUnit,
    tight: Boolean,
    centeredHorizontal: Boolean = false,
    onToggleAmPm: () -> Unit,
    onClick: () -> Unit
) {
    val noFontPad = remember { PlatformTextStyle(includeFontPadding = false) }
    val endTimeAlpha by animateFloatAsState(
        targetValue = if (isBurst) 1f else 0f,
        animationSpec = tween(160),
        label = "endTimeAlpha"
    )
    val hasSubtitle = isBurst || label.isNotBlank()
    val subtitleAlpha by animateFloatAsState(
        targetValue = if (hasSubtitle) 1f else 0f,
        animationSpec = tween(160),
        label = "subtitleAlpha"
    )
    val primaryTimeText = PolarDialMath.formatTimeShort(firstMinute, is24Hour)

    if (horizontal) {
        if (centeredHorizontal) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.width(172.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Edit alarm time",
                                onClick = onClick
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = primaryTimeText,
                            style = TextStyle(
                                fontFamily = clockFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = fontSize,
                                lineHeight = fontSize * 1.02f,
                                letterSpacing = (-1.1).sp,
                                fontFeatureSettings = "tnum",
                                platformStyle = noFontPad
                            ),
                            textAlign = TextAlign.Center,
                            color = BurstColors.OnSurface,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.width(136.dp)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit alarm time",
                            tint = BurstColors.Outline.copy(alpha = 0.7f),
                            modifier = Modifier
                                .padding(bottom = 8.dp)
                                .size(14.dp)
                        )
                    }
                    Box(
                        modifier = Modifier.height(18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier.alpha(subtitleAlpha),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isBurst) {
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
                                        fontSize = 13.sp,
                                        lineHeight = 16.sp,
                                        fontFeatureSettings = "tnum",
                                        platformStyle = noFontPad
                                    ),
                                    color = BurstColors.OnSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            if (isBurst && label.isNotBlank()) {
                                Text(text = "·", fontSize = 13.sp, color = BurstColors.Outline)
                            }
                            if (label.isNotBlank()) {
                                Text(
                                    text = label,
                                    style = TextStyle(
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.5.sp,
                                        lineHeight = 16.sp,
                                        platformStyle = noFontPad
                                    ),
                                    color = BurstColors.Primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier.height(54.dp),
                    contentAlignment = Alignment.Center
                ) {
                    HalfDayPillToggle(
                        isPmStart = isPmStart,
                        is24Hour = is24Hour,
                        compact = false,
                        onToggleAmPm = onToggleAmPm
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(if (tight) 6.dp else 10.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "Edit alarm time",
                            onClick = onClick
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = primaryTimeText,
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
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit alarm time",
                        tint = BurstColors.Outline.copy(alpha = 0.7f),
                        modifier = Modifier
                            .padding(bottom = if (tight) 6.dp else 8.dp)
                            .size(if (tight) 12.dp else 14.dp)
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
                                fontSize = if (tight) 12.sp else 14.sp,
                                fontFeatureSettings = "tnum",
                                platformStyle = noFontPad
                            ),
                            color = BurstColors.OnSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                HalfDayPillToggle(
                    isPmStart = isPmStart,
                    is24Hour = is24Hour,
                    compact = tight,
                    onToggleAmPm = onToggleAmPm,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.width(152.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "Edit alarm time",
                            onClick = onClick
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = primaryTimeText,
                        style = TextStyle(
                            fontFamily = clockFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = fontSize,
                            lineHeight = 42.sp,
                            letterSpacing = (-1.0).sp,
                            fontFeatureSettings = "tnum",
                            platformStyle = noFontPad
                        ),
                        textAlign = TextAlign.Center,
                        color = BurstColors.OnSurface,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.width(114.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit alarm time",
                        tint = BurstColors.Outline.copy(alpha = 0.7f),
                        modifier = Modifier.size(14.dp)
                    )
                }

                Box(
                    modifier = Modifier.height(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.alpha(subtitleAlpha),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isBurst) {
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
                                    fontSize = 13.sp,
                                    lineHeight = 16.sp,
                                    fontFeatureSettings = "tnum",
                                    platformStyle = noFontPad
                                ),
                                color = BurstColors.OnSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        if (isBurst && label.isNotBlank()) {
                            Text(
                                text = "·",
                                fontSize = 13.sp,
                                color = BurstColors.Outline
                            )
                        }
                        if (label.isNotBlank()) {
                            Text(
                                text = label,
                                style = TextStyle(
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.5.sp,
                                    lineHeight = 16.sp,
                                    platformStyle = noFontPad
                                ),
                                color = BurstColors.Primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier.height(46.dp),
                contentAlignment = Alignment.Center
            ) {
                HalfDayPillToggle(
                    isPmStart = isPmStart,
                    is24Hour = is24Hour,
                    compact = false,
                    onToggleAmPm = onToggleAmPm
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PresetsStrip(
    presetSlots: List<BurstPreset?>,
    armedPresetKeys: Set<String>,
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
                    .clip(CircleShape)
                    .background(BurstColors.SurfaceLow)
                    .border(1.dp, BurstColors.SubtleHairline, CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Edit presets"
                    ) { onOpenPresetsSheet(0) }
                    .padding(horizontal = 10.dp, vertical = if (compact) 3.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = BurstColors.Primary,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "Edit",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BurstColors.Primary
                )
            }
        }

        val chipHeight = if (compact) 48.dp else 56.dp
        val chipShape = RoundedCornerShape(if (compact) 14.dp else 16.dp)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
        ) {
            presetSlots.take(3).forEachIndexed { slotIdx, preset ->
                if (preset == null) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(chipHeight)
                            .clip(chipShape)
                            .background(BurstColors.SurfaceLow.copy(alpha = 0.65f))
                            .border(1.dp, BurstColors.SubtleHairline, chipShape)
                            .clickable(role = Role.Button) { onOpenPresetsSheet(slotIdx) }
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add preset",
                            tint = BurstColors.Outline,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Add",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = BurstColors.Outline
                        )
                    }
                } else {
                    val isArmed = preset.key in armedPresetKeys
                    val isStagedOnDial =
                        preset.startTimeMinutes == firstMinute &&
                            preset.count == alarmCount &&
                            preset.intervalMinutes == intervalMin
                    val bg = when {
                        isArmed -> BurstColors.EmeraldTint
                        isStagedOnDial || preset.isPinned -> BurstColors.SurfaceLowest
                        else -> BurstColors.SurfaceLow
                    }
                    val borderColor = when {
                        isArmed -> BurstColors.EmeraldBorder
                        isStagedOnDial -> BurstColors.Outline
                        preset.isPinned -> BurstColors.SubtleHairline
                        else -> Color.Transparent
                    }
                    val borderWidth = if (isArmed || isStagedOnDial) 1.5.dp else 1.dp
                    val primaryTextColor = if (isArmed) BurstColors.EmeraldInk else BurstColors.OnSurface
                    val secondaryTextColor = if (isArmed) {
                        BurstColors.EmeraldInk.copy(alpha = 0.78f)
                    } else {
                        BurstColors.OnSurfaceVariant
                    }
                    val timeFontSize = when {
                        compact && !is24Hour -> 11.5.sp
                        compact -> 13.sp
                        !is24Hour -> 13.sp
                        else -> 14.5.sp
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(chipHeight)
                            .clip(chipShape)
                            .background(bg)
                            .border(borderWidth, borderColor, chipShape)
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
                                vertical = if (compact) 6.dp else 8.dp
                            ),
                        verticalArrangement = Arrangement.SpaceBetween,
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
                                    fontWeight = if (isArmed || preset.isPinned) FontWeight.SemiBold else FontWeight.Medium,
                                    fontSize = timeFontSize,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = primaryTextColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (preset.isPinned) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = "Pinned",
                                        tint = if (isArmed) BurstColors.EmeraldIcon else BurstColors.Primary,
                                        modifier = Modifier.size(if (compact) 11.dp else 12.dp)
                                    )
                                }
                                if (isArmed) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.5.dp)
                                            .clip(CircleShape)
                                            .background(BurstColors.EmeraldIcon)
                                    )
                                }
                            }
                        }

                        if (preset.label.isBlank()) {
                            Text(
                                text = if (preset.count > 1) {
                                    "${preset.count}× · ${preset.intervalMinutes}m"
                                } else {
                                    "Single"
                                },
                                style = TextStyle(
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = if (compact) 10.sp else 11.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = secondaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = preset.label,
                                    style = TextStyle(
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = if (compact) 10.sp else 11.sp
                                    ),
                                    color = secondaryTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (preset.count > 1) {
                                        "${preset.count}×${preset.intervalMinutes}m"
                                    } else {
                                        "1×"
                                    },
                                    style = TextStyle(
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = if (compact) 9.5.sp else 10.5.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = secondaryTextColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DialScheduleSheet(
    repeatDays: Set<Int>,
    label: String,
    firstMinute: Int,
    nowMinuteOfDay: Int,
    onRepeatDaysChange: (Set<Int>) -> Unit,
    onLabelChange: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val useLandscapeModal = rememberUseLandscapeModalLayout()
    val view = LocalView.current
    val scheduleSummary = remember(repeatDays, firstMinute, nowMinuteOfDay) {
        PolarDialMath.formatRepeatSummary(repeatDays, firstMinute, nowMinuteOfDay)
    }

    val weekdaysSet = remember {
        setOf(
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY
        )
    }
    val everydaySet = remember {
        setOf(
            Calendar.SUNDAY,
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY,
            Calendar.SATURDAY
        )
    }
    val dayItems = remember {
        listOf(
            Triple(Calendar.MONDAY, "M", "Monday"),
            Triple(Calendar.TUESDAY, "T", "Tuesday"),
            Triple(Calendar.WEDNESDAY, "W", "Wednesday"),
            Triple(Calendar.THURSDAY, "T", "Thursday"),
            Triple(Calendar.FRIDAY, "F", "Friday"),
            Triple(Calendar.SATURDAY, "S", "Saturday"),
            Triple(Calendar.SUNDAY, "S", "Sunday")
        )
    }

    @Composable
    fun SheetBody(compact: Boolean, modifier: Modifier = Modifier) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 16.dp)
        ) {
            BurstSheetHeader(
                title = "Repeat & Label",
                subtitle = if (repeatDays.isEmpty()) "One-shot ($scheduleSummary)" else scheduleSummary,
                compact = compact,
                onDone = onDismiss
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "REPEAT",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = BurstColors.OnSurfaceVariant
                )

                // Quick repeat shortcuts
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "One-shot" to emptySet<Int>(),
                        "Weekdays" to weekdaysSet,
                        "Every day" to everydaySet
                    ).forEach { (pillLabel, presetDays) ->
                        val selected = repeatDays == presetDays
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (selected) BurstColors.Primary else BurstColors.SurfaceLow)
                                .border(
                                    1.dp,
                                    if (selected) BurstColors.Primary else BurstColors.SubtleHairline,
                                    CircleShape
                                )
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onRepeatDaysChange(presetDays)
                                    }
                                )
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = pillLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) BurstColors.OnPrimary else BurstColors.OnSurface,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Individual weekday chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    dayItems.forEach { (calDay, letter, fullName) ->
                        val selected = calDay in repeatDays
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(CircleShape)
                                .semantics { contentDescription = fullName }
                                .toggleable(
                                    value = selected,
                                    role = Role.Checkbox,
                                    onValueChange = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onRepeatDaysChange(
                                            if (selected) repeatDays - calDay else repeatDays + calDay
                                        )
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) BurstColors.Primary else BurstColors.SurfaceLow),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = letter,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) BurstColors.OnPrimary else BurstColors.OnSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "LABEL",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = BurstColors.OnSurfaceVariant
                )

                OutlinedTextField(
                    value = label,
                    onValueChange = { onLabelChange(it.take(40)) },
                    placeholder = {
                        Text(
                            text = "e.g. Morning workout, Flight",
                            color = BurstColors.OnSurfaceVariant.copy(alpha = 0.6f)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BurstColors.Primary,
                        unfocusedBorderColor = BurstColors.SubtleHairline,
                        focusedContainerColor = BurstColors.SurfaceLowest,
                        unfocusedContainerColor = BurstColors.SurfaceLowest,
                        focusedTextColor = BurstColors.OnSurface,
                        unfocusedTextColor = BurstColors.OnSurface,
                        cursorColor = BurstColors.Primary
                    ),
                    trailingIcon = if (label.isNotEmpty()) {
                        {
                            IconButton(onClick = { onLabelChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear label",
                                    tint = BurstColors.OnSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else null,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onDismiss() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (useLandscapeModal) {
        AdaptiveWideModalDialog(
            onDismissRequest = onDismiss,
            maxDialogWidth = 520.dp
        ) {
            SheetBody(
                compact = true,
                modifier = Modifier
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            )
        }
    } else {
        val antiBounceNestedScroll = rememberAntiBounceSheetNestedScroll()
        BurstModalBottomSheet(onDismissRequest = onDismiss) {
            SheetBody(
                compact = false,
                modifier = Modifier
                    .nestedScroll(antiBounceNestedScroll)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = BurstTokens.SheetPaddingHorizontal)
                    .padding(bottom = 24.dp)
            )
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
            onArmDial = {},
            onApplyPreset = {},
            onTogglePinPresetSlot = {},
            onOpenPresetsSheet = {},
            onOpenBurstsSheet = {}
        )
    }
}
