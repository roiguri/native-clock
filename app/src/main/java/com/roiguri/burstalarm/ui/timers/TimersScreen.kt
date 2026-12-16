package com.roiguri.burstalarm.ui.timers

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.model.TimerItem
import com.roiguri.burstalarm.model.TimerMath
import com.roiguri.burstalarm.model.TimerPreset
import com.roiguri.burstalarm.model.TimerStatus
import com.roiguri.burstalarm.model.WorkoutConfig
import com.roiguri.burstalarm.model.WorkoutSoundPack
import com.roiguri.burstalarm.ui.AdaptiveLayoutMath
import com.roiguri.burstalarm.ui.AdaptiveWideModalDialog
import com.roiguri.burstalarm.ui.BurstWindowLayout
import com.roiguri.burstalarm.ui.rememberUseLandscapeModalLayout
import com.roiguri.burstalarm.ui.designsystem.BurstConfirmDialog
import com.roiguri.burstalarm.ui.designsystem.BurstFonts
import com.roiguri.burstalarm.ui.designsystem.BurstSegmentedControl
import com.roiguri.burstalarm.ui.designsystem.BurstTokens
import com.roiguri.burstalarm.ui.theme.BurstColors
import com.roiguri.burstalarm.workout.WorkoutRunState
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class TimersMode(val label: String) {
    TIMER("Timer"),
    WORKOUT("Workout")
}

@Composable
fun TimersScreen(
    mode: TimersMode,
    onModeChange: (TimersMode) -> Unit,
    timers: List<TimerItem>,
    presetSlots: List<TimerPreset?>,
    recentLabels: List<String>,
    onStartTimer: (durationSeconds: Int, label: String) -> Unit,
    onStartPreset: (TimerPreset) -> Unit,
    onUpdatePresetSlot: (Int, TimerPreset?) -> Unit,
    onPauseTimer: (TimerItem) -> Unit,
    onResumeTimer: (TimerItem) -> Unit,
    onAddOneMinute: (TimerItem) -> Unit,
    onUpdateTimerLabel: (Long, String) -> Unit,
    onDeleteTimer: (TimerItem) -> Unit,
    workoutDraft: WorkoutConfig,
    onWorkoutDraftChange: (WorkoutConfig) -> Unit,
    workoutTemplates: List<WorkoutConfig>,
    recentWorkoutExercises: List<String>,
    workoutSoundPack: WorkoutSoundPack,
    speakWorkoutExercises: Boolean,
    onSelectWorkoutSoundPack: (WorkoutSoundPack) -> Unit,
    onToggleSpeakWorkoutExercises: (Boolean) -> Unit,
    workoutRunState: WorkoutRunState?,
    onStartWorkout: (WorkoutConfig) -> Unit,
    onPauseWorkout: () -> Unit,
    onResumeWorkout: () -> Unit,
    onSkipWorkoutPhase: () -> Unit,
    onRestartWorkoutSet: () -> Unit,
    onStopWorkout: () -> Unit,
    onSaveWorkoutTemplate: (WorkoutConfig) -> Unit,
    onDeleteWorkoutTemplate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (mode == TimersMode.WORKOUT) {
        WorkoutModeContent(
            draftConfig = workoutDraft,
            onDraftChange = onWorkoutDraftChange,
            templates = workoutTemplates,
            recentExercises = recentWorkoutExercises,
            soundPack = workoutSoundPack,
            speakExercises = speakWorkoutExercises,
            onSelectSoundPack = onSelectWorkoutSoundPack,
            onToggleSpeakExercises = onToggleSpeakWorkoutExercises,
            runState = workoutRunState,
            onStartWorkout = onStartWorkout,
            onPauseWorkout = onPauseWorkout,
            onResumeWorkout = onResumeWorkout,
            onSkipPhase = onSkipWorkoutPhase,
            onRestartSet = onRestartWorkoutSet,
            onStopWorkout = onStopWorkout,
            onSaveTemplate = onSaveWorkoutTemplate,
            onDeleteTemplate = onDeleteWorkoutTemplate,
            headerContent = {
                TimersHeaderRow(
                    mode = mode,
                    onModeChange = onModeChange,
                    showCloseComposer = false,
                    onCloseComposer = {}
                )
            },
            modifier = modifier
        )
        return
    }
    var rawDigits by rememberSaveable { mutableStateOf("") }
    var draftLabel by rememberSaveable { mutableStateOf("") }
    var showComposerOverlay by rememberSaveable { mutableStateOf(false) }
    var showPresetsSheet by rememberSaveable { mutableStateOf(false) }
    var showDraftLabelDialog by rememberSaveable { mutableStateOf(false) }
    var editingLabelTimerId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingDeleteTimerId by rememberSaveable { mutableStateOf<Long?>(null) }

    val handleRequestDeleteTimer: (TimerItem) -> Unit = { timer ->
        if (timer.status == TimerStatus.RINGING) {
            onDeleteTimer(timer)
        } else {
            pendingDeleteTimerId = timer.id
        }
    }

    val hasRunningTimer = timers.any { it.status == TimerStatus.RUNNING }
    var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(hasRunningTimer, timers.size) {
        nowEpochMs = System.currentTimeMillis()
        while (hasRunningTimer) {
            delay(200L)
            nowEpochMs = System.currentTimeMillis()
        }
    }

    // Automatically return to composer if all timers are removed
    LaunchedEffect(timers.isEmpty()) {
        if (timers.isEmpty()) {
            showComposerOverlay = false
        }
    }

    val sortedPresets = remember(presetSlots) {
        presetSlots.filterNotNull().sortedBy { it.durationSeconds }
    }

    val expressiveClockFont = BurstFonts.rememberExpressiveClockFont(weight = 640, width = 106f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(BurstColors.Surface)
    ) {
        val windowLayout = AdaptiveLayoutMath.resolveWindowLayout(maxWidth.value, maxHeight.value)
        val isExpandedTwoPane = windowLayout == BurstWindowLayout.EXPANDED_TWO_PANE
        val isLandscapeSplit = windowLayout.isLandscapeSplit
        val showComposer = timers.isEmpty() || showComposerOverlay

        if (isExpandedTwoPane) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    TimersHeaderRow(
                        mode = mode,
                        onModeChange = onModeChange,
                        showCloseComposer = false,
                        onCloseComposer = {}
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    TimerComposerContent(
                        rawDigits = rawDigits,
                        draftLabel = draftLabel,
                        clockFont = expressiveClockFont,
                        compact = false,
                        onAppendDigit = { rawDigits = TimerMath.appendDigit(rawDigits, it) },
                        onBackspace = { rawDigits = TimerMath.backspace(rawDigits) },
                        onOpenLabelDialog = { showDraftLabelDialog = true },
                        onClearLabel = { draftLabel = "" },
                        onStart = {
                            val sec = TimerMath.digitsToSeconds(rawDigits)
                            if (sec > 0) {
                                onStartTimer(sec, draftLabel)
                                rawDigits = ""
                                draftLabel = ""
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    TimerPresetsStrip(
                        presets = sortedPresets,
                        onStartPreset = onStartPreset,
                        onOpenEditor = { showPresetsSheet = true }
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Text(
                        text = if (timers.isEmpty()) "ACTIVE TIMERS" else "ACTIVE TIMERS · ${timers.size}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        color = BurstColors.Outline,
                        modifier = Modifier.padding(top = 8.dp, bottom = 10.dp, start = 4.dp)
                    )
                    if (timers.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Start a timer or tap a preset",
                                fontSize = 14.sp,
                                color = BurstColors.OnSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp)
                        ) {
                            items(timers, key = { it.id }) { timer ->
                                CompactTimerCard(
                                    timer = timer,
                                    nowEpochMs = nowEpochMs,
                                    clockFont = expressiveClockFont,
                                    onTapLabel = { editingLabelTimerId = timer.id },
                                    onAddOneMinute = { onAddOneMinute(timer) },
                                    onPause = { onPauseTimer(timer) },
                                    onResume = { onResumeTimer(timer) },
                                    onDelete = { handleRequestDeleteTimer(timer) }
                                )
                            }
                        }
                    }
                }
            }
        } else if (showComposer) {
            if (isLandscapeSplit) {
                // 2-Column Landscape Composer: presets + readout + Start on left, circular keypad on right
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    TimersHeaderRow(
                        mode = mode,
                        onModeChange = onModeChange,
                        showCloseComposer = timers.isNotEmpty(),
                        onCloseComposer = { showComposerOverlay = false }
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LabelTriggerPill(
                                label = draftLabel,
                                onClick = { showDraftLabelDialog = true },
                                onClear = { draftLabel = "" }
                            )
                            HeroDurationDisplay(
                                rawDigits = rawDigits,
                                clockFont = expressiveClockFont,
                                compact = true
                            )
                            val totalSec = TimerMath.digitsToSeconds(rawDigits)
                            StartTimerButton(
                                enabled = totalSec > 0,
                                compact = true,
                                onClick = {
                                    if (totalSec > 0) {
                                        onStartTimer(totalSec, draftLabel)
                                        rawDigits = ""
                                        draftLabel = ""
                                        showComposerOverlay = false
                                    }
                                }
                            )
                            TimerPresetsStrip(
                                presets = sortedPresets,
                                onStartPreset = { preset ->
                                    onStartPreset(preset)
                                    showComposerOverlay = false
                                },
                                onOpenEditor = { showPresetsSheet = true }
                            )
                        }

                        Box(
                            modifier = Modifier.weight(0.95f),
                            contentAlignment = Alignment.Center
                        ) {
                            TimerNumericKeypad(
                                compact = true,
                                onAppendDigit = { rawDigits = TimerMath.appendDigit(rawDigits, it) },
                                onBackspace = { rawDigits = TimerMath.backspace(rawDigits) }
                            )
                        }
                    }
                }
            } else {
                // Portrait / Medium Centered Composer
                val isTinyHeight = maxHeight < AdaptiveLayoutMath.COMPACT_HEIGHT_MAX_DP.dp
                val hPad = if (windowLayout == BurstWindowLayout.MEDIUM_CENTERED) {
                    BurstTokens.ScreenPaddingHorizontalMedium
                } else {
                    BurstTokens.ScreenPaddingHorizontal
                }
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .then(
                                if (windowLayout == BurstWindowLayout.MEDIUM_CENTERED) {
                                    Modifier.widthIn(max = 560.dp)
                                } else {
                                    Modifier
                                }
                            )
                            .fillMaxSize()
                            .then(if (isTinyHeight) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                            .padding(horizontal = hPad)
                            .padding(top = 10.dp, bottom = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TimersHeaderRow(
                            mode = mode,
                            onModeChange = onModeChange,
                            showCloseComposer = timers.isNotEmpty(),
                            onCloseComposer = { showComposerOverlay = false }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TimerComposerContent(
                            rawDigits = rawDigits,
                            draftLabel = draftLabel,
                            clockFont = expressiveClockFont,
                            compact = isTinyHeight,
                            onAppendDigit = { rawDigits = TimerMath.appendDigit(rawDigits, it) },
                            onBackspace = { rawDigits = TimerMath.backspace(rawDigits) },
                            onOpenLabelDialog = { showDraftLabelDialog = true },
                            onClearLabel = { draftLabel = "" },
                            onStart = {
                                val sec = TimerMath.digitsToSeconds(rawDigits)
                                if (sec > 0) {
                                    onStartTimer(sec, draftLabel)
                                    rawDigits = ""
                                    draftLabel = ""
                                    showComposerOverlay = false
                                }
                            },
                            modifier = if (isTinyHeight) Modifier.fillMaxWidth() else Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        TimerPresetsStrip(
                            presets = sortedPresets,
                            onStartPreset = { preset ->
                                onStartPreset(preset)
                                showComposerOverlay = false
                            },
                            onOpenEditor = { showPresetsSheet = true }
                        )
                    }
                }
            }
        } else {
            // Active Simultaneous Timers View (Compact Cards)
            val hPad = when (windowLayout) {
                BurstWindowLayout.MEDIUM_CENTERED -> BurstTokens.ScreenPaddingHorizontalMedium
                BurstWindowLayout.LANDSCAPE_COMPACT -> 18.dp
                else -> BurstTokens.ScreenPaddingHorizontal
            }
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .then(
                            if (windowLayout == BurstWindowLayout.MEDIUM_CENTERED) {
                                Modifier.widthIn(max = 560.dp)
                            } else {
                                Modifier
                            }
                        )
                        .fillMaxSize()
                        .padding(horizontal = hPad)
                        .padding(top = 10.dp)
                ) {
                    TimersHeaderRow(
                        mode = mode,
                        onModeChange = onModeChange,
                        showCloseComposer = false,
                        onCloseComposer = {}
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    if (isLandscapeSplit && timers.size > 1) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.Bottom),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp)
                        ) {
                            items(timers, key = { it.id }) { timer ->
                                CompactTimerCard(
                                    timer = timer,
                                    nowEpochMs = nowEpochMs,
                                    clockFont = expressiveClockFont,
                                    onTapLabel = { editingLabelTimerId = timer.id },
                                    onAddOneMinute = { onAddOneMinute(timer) },
                                    onPause = { onPauseTimer(timer) },
                                    onResume = { onResumeTimer(timer) },
                                    onDelete = { handleRequestDeleteTimer(timer) }
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.Bottom),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp)
                        ) {
                            items(timers, key = { it.id }) { timer ->
                                CompactTimerCard(
                                    timer = timer,
                                    nowEpochMs = nowEpochMs,
                                    clockFont = expressiveClockFont,
                                    onTapLabel = { editingLabelTimerId = timer.id },
                                    onAddOneMinute = { onAddOneMinute(timer) },
                                    onPause = { onPauseTimer(timer) },
                                    onResume = { onResumeTimer(timer) },
                                    onDelete = { handleRequestDeleteTimer(timer) }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        NewTimerBottomButton(
                            compact = isLandscapeSplit,
                            onClick = { showComposerOverlay = true }
                        )
                    }

                    TimerPresetsStrip(
                        presets = sortedPresets,
                        onStartPreset = onStartPreset,
                        onOpenEditor = { showPresetsSheet = true },
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
            }
        }
    }

    if (showPresetsSheet) {
        TimerPresetsSheet(
            slots = presetSlots,
            recentLabels = recentLabels,
            onUpdateSlot = onUpdatePresetSlot,
            onDismiss = { showPresetsSheet = false }
        )
    }

    if (showDraftLabelDialog) {
        TimerTagAutocompleteDialog(
            initialLabel = draftLabel,
            recentLabels = recentLabels,
            onConfirm = { picked ->
                draftLabel = picked
                showDraftLabelDialog = false
            },
            onDismiss = { showDraftLabelDialog = false }
        )
    }

    val editingTimer = editingLabelTimerId?.let { id -> timers.find { it.id == id } }
    if (editingTimer != null) {
        TimerTagAutocompleteDialog(
            initialLabel = editingTimer.label,
            recentLabels = recentLabels,
            onConfirm = { picked ->
                onUpdateTimerLabel(editingTimer.id, picked)
                editingLabelTimerId = null
            },
            onDismiss = { editingLabelTimerId = null }
        )
    }

    val deleteTimer = pendingDeleteTimerId?.let { id -> timers.find { it.id == id } }
    if (deleteTimer != null) {
        val durationLabel = TimerMath.formatPresetDuration((deleteTimer.initialDurationMs / 1000L).toInt())
        val desc = if (deleteTimer.label.isNotBlank()) "'${deleteTimer.label}' ($durationLabel)" else "$durationLabel timer"
        BurstConfirmDialog(
            title = "Delete timer?",
            message = "Stop and remove $desc?",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                onDeleteTimer(deleteTimer)
                pendingDeleteTimerId = null
            },
            onDismiss = { pendingDeleteTimerId = null }
        )
    }
}

@Composable
private fun TimersHeaderRow(
    mode: TimersMode,
    onModeChange: (TimersMode) -> Unit,
    showCloseComposer: Boolean,
    onCloseComposer: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Timers",
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.4).sp,
            color = BurstColors.OnSurface
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showCloseComposer) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(BurstColors.SurfaceHigh)
                        .clickable(role = Role.Button, onClick = onCloseComposer)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "Active",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.OnSurface
                    )
                }
            }

            BurstSegmentedControl(
                options = TimersMode.entries,
                selected = mode,
                labelFor = { it.label },
                onSelect = onModeChange,
                compact = true,
                modifier = Modifier.width(172.dp)
            )
        }
    }
}

@Composable
private fun TimerPresetsStrip(
    presets: List<TimerPreset>,
    onStartPreset: (TimerPreset) -> Unit,
    onOpenEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val slots = List(4) { idx -> presets.getOrNull(idx) }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        slots.forEach { preset ->
            val labelText = preset?.let {
                if (it.label.isNotBlank()) {
                    "${TimerMath.formatPresetDuration(it.durationSeconds)} · ${it.label}"
                } else {
                    TimerMath.formatPresetDuration(it.durationSeconds)
                }
            } ?: "+ Set"

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(CircleShape)
                    .background(BurstColors.SurfaceLowest)
                    .border(1.dp, BurstColors.SubtleHairline, CircleShape)
                    .clickable(role = Role.Button) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        if (preset != null) {
                            onStartPreset(preset)
                        } else {
                            onOpenEditor()
                        }
                    }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelText,
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (preset != null) BurstColors.OnSurface else BurstColors.Outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(BurstColors.SurfaceLow)
                .clickable(role = Role.Button, onClick = onOpenEditor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Edit timer presets",
                tint = BurstColors.OnSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun TimerComposerContent(
    rawDigits: String,
    draftLabel: String,
    clockFont: FontFamily,
    compact: Boolean,
    onAppendDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onOpenLabelDialog: () -> Unit,
    onClearLabel: () -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalSec = TimerMath.digitsToSeconds(rawDigits)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        LabelTriggerPill(
            label = draftLabel,
            onClick = onOpenLabelDialog,
            onClear = onClearLabel
        )

        HeroDurationDisplay(
            rawDigits = rawDigits,
            clockFont = clockFont,
            compact = compact
        )

        TimerNumericKeypad(
            compact = compact,
            onAppendDigit = onAppendDigit,
            onBackspace = onBackspace
        )

        StartTimerButton(
            enabled = totalSec > 0,
            compact = compact,
            onClick = onStart
        )
    }
}

@Composable
private fun LabelTriggerPill(
    label: String,
    onClick: () -> Unit,
    onClear: () -> Unit
) {
    val hasLabel = label.isNotBlank()
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (hasLabel) BurstColors.PrimaryFixed else BurstColors.SurfaceLow)
            .border(
                0.75.dp,
                if (hasLabel) BurstColors.Primary.copy(alpha = 0.35f) else BurstColors.SubtleHairline,
                CircleShape
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Label,
            contentDescription = null,
            tint = if (hasLabel) BurstColors.OnPrimaryFixedVariant else BurstColors.OnSurfaceVariant,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = if (hasLabel) label else "Add tag",
            fontSize = 13.sp,
            fontWeight = if (hasLabel) FontWeight.SemiBold else FontWeight.Medium,
            color = if (hasLabel) BurstColors.OnPrimaryFixed else BurstColors.OnSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (hasLabel) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onClear),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear tag",
                    tint = BurstColors.OnPrimaryFixedVariant,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun HeroDurationDisplay(
    rawDigits: String,
    clockFont: FontFamily,
    compact: Boolean
) {
    val (hh, mm, ss) = TimerMath.digitsToDisplayTriple(rawDigits)
    val isEmpty = rawDigits.isEmpty()
    val digitColor = if (isEmpty) BurstColors.Outline.copy(alpha = 0.72f) else BurstColors.OnSurface
    val colonColor = if (isEmpty) BurstColors.Outline.copy(alpha = 0.62f) else BurstColors.OnSurfaceVariant
    val fontSize = if (compact) 40.sp else 52.sp
    val noFontPad = remember { PlatformTextStyle(includeFontPadding = false) }

    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DurationUnitColumn(value = hh, unit = "h", fontSize = fontSize, clockFont = clockFont, color = digitColor, noFontPad = noFontPad)
        DurationColonColumn(fontSize = fontSize, clockFont = clockFont, color = colonColor, noFontPad = noFontPad)
        DurationUnitColumn(value = mm, unit = "m", fontSize = fontSize, clockFont = clockFont, color = digitColor, noFontPad = noFontPad)
        DurationColonColumn(fontSize = fontSize, clockFont = clockFont, color = colonColor, noFontPad = noFontPad)
        DurationUnitColumn(value = ss, unit = "s", fontSize = fontSize, clockFont = clockFont, color = digitColor, noFontPad = noFontPad)
    }
}

@Composable
private fun DurationColonColumn(
    fontSize: androidx.compose.ui.unit.TextUnit,
    clockFont: FontFamily,
    color: Color,
    noFontPad: PlatformTextStyle
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = ":",
            style = TextStyle(
                fontFamily = clockFont,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                platformStyle = noFontPad
            ),
            color = color
        )
        Text(
            text = " ",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = Color.Transparent
        )
    }
}

@Composable
private fun DurationUnitColumn(
    value: String,
    unit: String,
    fontSize: androidx.compose.ui.unit.TextUnit,
    clockFont: FontFamily,
    color: Color,
    noFontPad: PlatformTextStyle
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = TextStyle(
                fontFamily = clockFont,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                fontFeatureSettings = "tnum",
                platformStyle = noFontPad
            ),
            color = color
        )
        Text(
            text = unit,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = BurstColors.Outline
        )
    }
}

@Composable
private fun TimerNumericKeypad(
    compact: Boolean,
    onAppendDigit: (String) -> Unit,
    onBackspace: () -> Unit
) {
    val view = LocalView.current
    val keySize: Dp = if (compact) 54.dp else 66.dp
    val spacing: Dp = if (compact) 10.dp else 14.dp
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("00", "0", "DEL")
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                row.forEach { key ->
                    val isDel = key == "DEL"
                    Box(
                        modifier = Modifier
                            .size(keySize)
                            .clip(CircleShape)
                            .background(if (isDel) BurstColors.SurfaceContainer else BurstColors.SurfaceLow)
                            .border(0.75.dp, BurstColors.SubtleHairline, CircleShape)
                            .clickable(role = Role.Button) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                if (isDel) onBackspace() else onAppendDigit(key)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isDel) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "Backspace",
                                tint = BurstColors.OnSurfaceVariant,
                                modifier = Modifier.size(if (compact) 20.dp else 22.dp)
                            )
                        } else {
                            Text(
                                text = key,
                                style = TextStyle(
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = if (compact) 20.sp else 24.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = BurstColors.OnSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StartTimerButton(
    enabled: Boolean,
    compact: Boolean,
    onClick: () -> Unit
) {
    val view = LocalView.current
    Button(
        onClick = {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onClick()
        },
        enabled = enabled,
        modifier = Modifier
            .widthIn(min = 180.dp)
            .height(if (compact) 46.dp else 52.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = BurstColors.Primary,
            contentColor = Color.White,
            disabledContainerColor = BurstColors.SurfaceHigh,
            disabledContentColor = BurstColors.Outline
        )
    ) {
        Text(
            text = "Start Timer",
            fontSize = if (compact) 14.sp else 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun NewTimerBottomButton(
    compact: Boolean,
    onClick: () -> Unit
) {
    val view = LocalView.current
    Button(
        onClick = {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onClick()
        },
        modifier = Modifier
            .widthIn(min = 160.dp)
            .height(if (compact) 42.dp else 46.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = BurstColors.Primary,
            contentColor = Color.White
        )
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "New Timer",
            fontSize = if (compact) 13.5.sp else 14.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Compact, scannable active timer card (~96-108dp tall) so 3–4 simultaneous timers fit on screen.
 */
@Composable
private fun CompactTimerCard(
    timer: TimerItem,
    nowEpochMs: Long,
    clockFont: FontFamily,
    onTapLabel: () -> Unit,
    onAddOneMinute: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit
) {
    val view = LocalView.current
    val remainingMs = timer.currentRemainingMs(nowEpochMs)
    val progress = timer.progressFraction(nowEpochMs)
    val isRunning = timer.status == TimerStatus.RUNNING
    val isRinging = timer.status == TimerStatus.RINGING
    val cardShape = RoundedCornerShape(BurstTokens.SectionCardCorner)
    val noFontPad = remember { PlatformTextStyle(includeFontPadding = false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(BurstColors.SurfaceLowest)
            .border(
                width = 1.dp,
                color = if (isRinging) BurstColors.Primary else BurstColors.SubtleHairline,
                shape = cardShape
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Compact Horological Progress Ring
        CompactHorologicalRing(
            progress = progress,
            isRunning = isRunning,
            isRinging = isRinging,
            modifier = Modifier.size(56.dp)
        )

        // Label + Fredoka Countdown
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onTapLabel)
                    .padding(end = 4.dp, top = 1.dp, bottom = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (timer.label.isNotBlank()) timer.label.uppercase() else "ADD TAG",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = if (timer.label.isNotBlank()) BurstColors.OnSurfaceVariant else BurstColors.Outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = if (isRinging) "00:00" else TimerMath.formatCountdown(remainingMs),
                style = TextStyle(
                    fontFamily = clockFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                    letterSpacing = (-0.8).sp,
                    fontFeatureSettings = "tnum",
                    platformStyle = noFontPad
                ),
                color = when {
                    isRinging -> BurstColors.Primary
                    isRunning -> BurstColors.OnSurface
                    else -> BurstColors.OnSurfaceVariant
                },
                maxLines = 1
            )

            Text(
                text = when {
                    isRinging -> "Time's up"
                    isRunning -> "of ${TimerMath.formatPresetDuration((timer.initialDurationMs / 1000L).toInt())}"
                    else -> "Paused · ${TimerMath.formatPresetDuration((timer.initialDurationMs / 1000L).toInt())}"
                },
                fontSize = 11.sp,
                color = if (isRinging) BurstColors.Primary else BurstColors.Outline,
                maxLines = 1
            )
        }

        // Compact inline action cluster: +1m, Pause/Resume, Delete
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .height(38.dp)
                    .clip(CircleShape)
                    .background(BurstColors.SurfaceLow)
                    .clickable(role = Role.Button) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onAddOneMinute()
                    }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+1m",
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = BurstColors.OnSurface
                )
            }

            if (!isRinging) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isRunning) BurstColors.Primary else BurstColors.SurfaceContainer)
                        .clickable(role = Role.Button) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            if (isRunning) onPause() else onResume()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isRunning) "Pause timer" else "Resume timer",
                        tint = if (isRunning) Color.White else BurstColors.OnSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(BurstColors.SurfaceLow)
                    .clickable(role = Role.Button) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onDelete()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete timer",
                    tint = BurstColors.OnSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactHorologicalRing(
    progress: Float,
    isRunning: Boolean,
    isRinging: Boolean,
    modifier: Modifier = Modifier
) {
    val trackColor = BurstColors.SurfaceContainer
    val activeColor = when {
        isRinging || isRunning -> BurstColors.Primary
        else -> BurstColors.Outline.copy(alpha = 0.55f)
    }
    val tickColor = BurstColors.Outline.copy(alpha = 0.28f)

    Canvas(modifier = modifier) {
        val strokeWidth = 5.dp.toPx()
        val inset = strokeWidth / 2f + 3.dp.toPx()
        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
        val topLeft = Offset(inset, inset)

        // Subtle 24-tick outer horological ring
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = size.minDimension / 2f
        val innerR = outerR - 2.dp.toPx()
        for (i in 0 until 24) {
            val angle = (i * 15.0 - 90.0) * PI / 180.0
            val cosA = cos(angle).toFloat()
            val sinA = sin(angle).toFloat()
            drawLine(
                color = tickColor,
                start = Offset(cx + cosA * innerR, cy + sinA * innerR),
                end = Offset(cx + cosA * outerR, cy + sinA * outerR),
                strokeWidth = if (i % 6 == 0) 1.4.dp.toPx() else 0.8.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        drawArc(
            color = trackColor,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        val sweep = if (isRinging) 360f else (progress * 360f).coerceIn(0f, 360f)
        if (sweep > 0f) {
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimerTagAutocompleteDialog(
    initialLabel: String,
    recentLabels: List<String>,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val useLandscapeModal = rememberUseLandscapeModalLayout()
    var text by remember(initialLabel) { mutableStateOf(initialLabel) }
    val suggestions = remember(text, recentLabels) {
        TimerMath.filterTagSuggestions(query = text, recentTags = recentLabels, maxCount = 8)
    }

    @Composable
    fun DialogBody() {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 28) text = it },
                placeholder = { Text("e.g. Pasta, Tea, Laundry") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BurstColors.Primary,
                    unfocusedBorderColor = BurstColors.SubtleHairline,
                    focusedTextColor = BurstColors.OnSurface,
                    unfocusedTextColor = BurstColors.OnSurface
                )
            )

            if (suggestions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (text.isBlank()) "RECENT TAGS" else "SUGGESTIONS",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.9.sp,
                        color = BurstColors.Outline
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggestions.forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(BurstColors.SurfaceLow)
                                    .border(0.75.dp, BurstColors.SubtleHairline, CircleShape)
                                    .clickable(role = Role.Button) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onConfirm(tag)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = tag,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = BurstColors.OnSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (useLandscapeModal) {
        AdaptiveWideModalDialog(
            onDismissRequest = onDismiss,
            maxDialogWidth = 520.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Timer Tag",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = BurstColors.OnSurface
                )
                DialogBody()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = BurstColors.OnSurfaceVariant)
                    }
                    Button(
                        onClick = { onConfirm(text.trim()) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BurstColors.Primary,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Save", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BurstColors.Surface,
        shape = RoundedCornerShape(28.dp),
        titleContentColor = BurstColors.OnSurface,
        textContentColor = BurstColors.OnSurfaceVariant,
        title = {
            Text(
                text = "Timer Tag",
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp
            )
        },
        text = { DialogBody() },
        confirmButton = {
            Button(
                onClick = { onConfirm(text.trim()) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BurstColors.Primary,
                    contentColor = Color.White
                )
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = BurstColors.OnSurfaceVariant)
            }
        }
    )
}
