package com.roiguri.burstalarm.ui.timers

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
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
import com.roiguri.burstalarm.model.TimerMath
import com.roiguri.burstalarm.model.WorkoutConfig
import com.roiguri.burstalarm.model.WorkoutMath
import com.roiguri.burstalarm.model.WorkoutPhaseType
import com.roiguri.burstalarm.model.WorkoutSoundPack
import com.roiguri.burstalarm.ui.AdaptiveLayoutMath
import com.roiguri.burstalarm.ui.BurstWindowLayout
import com.roiguri.burstalarm.ui.designsystem.BurstConfirmDialog
import com.roiguri.burstalarm.ui.designsystem.BurstFonts
import com.roiguri.burstalarm.ui.designsystem.BurstTokens
import com.roiguri.burstalarm.ui.theme.BurstColors
import com.roiguri.burstalarm.workout.WorkoutRunState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WorkoutModeContent(
    draftConfig: WorkoutConfig,
    onDraftChange: (WorkoutConfig) -> Unit,
    templates: List<WorkoutConfig>,
    recentExercises: List<String>,
    soundPack: WorkoutSoundPack,
    speakExercises: Boolean,
    onSelectSoundPack: (WorkoutSoundPack) -> Unit,
    onToggleSpeakExercises: (Boolean) -> Unit,
    runState: WorkoutRunState?,
    onStartWorkout: (WorkoutConfig) -> Unit,
    onPauseWorkout: () -> Unit,
    onResumeWorkout: () -> Unit,
    onSkipPhase: () -> Unit,
    onRestartSet: () -> Unit,
    onStopWorkout: () -> Unit,
    onSaveTemplate: (WorkoutConfig) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    headerContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    if (runState != null) {
        WorkoutRunnerContent(
            runState = runState,
            onPause = onPauseWorkout,
            onResume = onResumeWorkout,
            onSkipPhase = onSkipPhase,
            onRestartSet = onRestartSet,
            onStop = onStopWorkout,
            onRepeat = { onStartWorkout(runState.config) },
            modifier = modifier
        )
    } else {
        WorkoutBuilderContent(
            config = draftConfig,
            onConfigChange = onDraftChange,
            templates = templates,
            recentExercises = recentExercises,
            soundPack = soundPack,
            speakExercises = speakExercises,
            onSelectSoundPack = onSelectSoundPack,
            onToggleSpeakExercises = onToggleSpeakExercises,
            onStartWorkout = { onStartWorkout(draftConfig) },
            onSaveTemplate = onSaveTemplate,
            onDeleteTemplate = onDeleteTemplate,
            headerContent = headerContent,
            modifier = modifier
        )
    }
}

@Composable
private fun WorkoutBuilderContent(
    config: WorkoutConfig,
    onConfigChange: (WorkoutConfig) -> Unit,
    templates: List<WorkoutConfig>,
    recentExercises: List<String>,
    soundPack: WorkoutSoundPack,
    speakExercises: Boolean,
    onSelectSoundPack: (WorkoutSoundPack) -> Unit,
    onToggleSpeakExercises: (Boolean) -> Unit,
    onStartWorkout: () -> Unit,
    onSaveTemplate: (WorkoutConfig) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    headerContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val clockFont = BurstFonts.rememberExpressiveClockFont(weight = 640, width = 106f)
    var editingField by remember { mutableStateOf<WorkoutTileField?>(null) }
    var showExercisesSheet by rememberSaveable { mutableStateOf(false) }
    var showSoundSheet by rememberSaveable { mutableStateOf(false) }
    var showSaveTemplateDialog by rememberSaveable { mutableStateOf(false) }
    var showTemplatesSheet by rememberSaveable { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(BurstColors.Surface)
    ) {
        val windowLayout = AdaptiveLayoutMath.resolveWindowLayout(maxWidth.value, maxHeight.value)
        val isWide = windowLayout.isWideHorizontal

        if (isWide) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                headerContent()
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroRhythmCard(
                            config = config,
                            clockFont = clockFont,
                            compact = true,
                            onOpenExercises = { showExercisesSheet = true },
                            onOpenSounds = { showSoundSheet = true }
                        )
                        StartWorkoutButton(compact = true, onClick = onStartWorkout)
                        WorkoutTemplateStrip(
                            templates = templates,
                            activeName = config.name,
                            onSelectTemplate = onConfigChange,
                            onSaveNew = { showSaveTemplateDialog = true },
                            onManageTemplates = { showTemplatesSheet = true }
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WorkoutTileGrid(
                            config = config,
                            clockFont = clockFont,
                            compact = true,
                            onConfigChange = onConfigChange,
                            onTapField = { editingField = it }
                        )
                    }
                }
            }
        } else {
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
                        .padding(horizontal = hPad)
                        .padding(top = 10.dp)
                ) {
                    headerContent()
                    Spacer(modifier = Modifier.height(10.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroRhythmCard(
                            config = config,
                            clockFont = clockFont,
                            compact = false,
                            onOpenExercises = { showExercisesSheet = true },
                            onOpenSounds = { showSoundSheet = true }
                        )

                        WorkoutTileGrid(
                            config = config,
                            clockFont = clockFont,
                            compact = false,
                            onConfigChange = onConfigChange,
                            onTapField = { editingField = it }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    StartWorkoutButton(compact = false, onClick = onStartWorkout)
                    Spacer(modifier = Modifier.height(10.dp))
                    WorkoutTemplateStrip(
                        templates = templates,
                        activeName = config.name,
                        onSelectTemplate = onConfigChange,
                        onSaveNew = { showSaveTemplateDialog = true },
                        onManageTemplates = { showTemplatesSheet = true },
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
            }
        }
    }

    val activeField = editingField
    if (activeField != null) {
        val currentVal = when (activeField) {
            WorkoutTileField.WORK -> config.workSec
            WorkoutTileField.REST -> config.restSec
            WorkoutTileField.PREP -> config.prepSec
            WorkoutTileField.CYCLE_REST -> config.cycleRestSec
            WorkoutTileField.SETS -> config.sets
            WorkoutTileField.CYCLES -> config.cycles
        }
        WorkoutDirectEditDialog(
            field = activeField,
            currentValue = currentVal,
            onConfirm = { newVal ->
                val updated = when (activeField) {
                    WorkoutTileField.WORK -> config.copy(workSec = newVal.coerceIn(WorkoutMath.MIN_WORK_SEC, WorkoutMath.MAX_PHASE_SEC))
                    WorkoutTileField.REST -> config.copy(restSec = newVal.coerceIn(0, WorkoutMath.MAX_PHASE_SEC))
                    WorkoutTileField.PREP -> config.copy(prepSec = newVal.coerceIn(0, WorkoutMath.MAX_PHASE_SEC))
                    WorkoutTileField.CYCLE_REST -> config.copy(cycleRestSec = newVal.coerceIn(0, WorkoutMath.MAX_PHASE_SEC))
                    WorkoutTileField.SETS -> config.copy(sets = newVal.coerceIn(WorkoutMath.MIN_SETS, WorkoutMath.MAX_SETS))
                    WorkoutTileField.CYCLES -> config.copy(cycles = newVal.coerceIn(WorkoutMath.MIN_CYCLES, WorkoutMath.MAX_CYCLES))
                }
                onConfigChange(updated)
                editingField = null
            },
            onDismiss = { editingField = null }
        )
    }

    if (showExercisesSheet) {
        WorkoutExercisesSheet(
            sets = config.sets,
            cycles = config.cycles,
            initialExercises = config.setExercises,
            recentExercises = recentExercises,
            onSave = { list -> onConfigChange(config.copy(setExercises = list)) },
            onDismiss = { showExercisesSheet = false }
        )
    }

    if (showSaveTemplateDialog) {
        SaveWorkoutTemplateDialog(
            initialName = config.name,
            onConfirm = { pickedName ->
                val saved = config.copy(
                    id = "custom_${System.currentTimeMillis()}",
                    name = pickedName
                )
                onSaveTemplate(saved)
                onConfigChange(saved)
                showSaveTemplateDialog = false
            },
            onDismiss = { showSaveTemplateDialog = false }
        )
    }

    if (showTemplatesSheet) {
        WorkoutTemplatesSheet(
            templates = templates,
            onSelectTemplate = onConfigChange,
            onDeleteTemplate = onDeleteTemplate,
            onDismiss = { showTemplatesSheet = false }
        )
    }

    if (showSoundSheet) {
        WorkoutSoundSheet(
            selectedPack = soundPack,
            speakExercises = speakExercises,
            onSelectPack = onSelectSoundPack,
            onToggleSpeakExercises = onToggleSpeakExercises,
            onDismiss = { showSoundSheet = false }
        )
    }
}

@Composable
private fun HeroRhythmCard(
    config: WorkoutConfig,
    clockFont: FontFamily,
    compact: Boolean,
    onOpenExercises: () -> Unit,
    onOpenSounds: () -> Unit
) {
    val totalSec = remember(config) { WorkoutMath.totalDurationSeconds(config) }
    val activeExercises = remember(config.sets, config.setExercises) { config.activeExerciseList() }
    val cardShape = RoundedCornerShape(BurstTokens.SectionCardCorner)
    val noFontPad = remember { PlatformTextStyle(includeFontPadding = false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(BurstColors.SurfaceLowest)
            .border(1.dp, BurstColors.SubtleHairline, cardShape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = if (compact) 11.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "TOTAL WORKOUT",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        color = BurstColors.Outline
                    )
                    Text(
                        text = WorkoutMath.formatTotalDuration(totalSec),
                        style = TextStyle(
                            fontFamily = clockFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (compact) 30.sp else 36.sp,
                            letterSpacing = (-1).sp,
                            fontFeatureSettings = "tnum",
                            platformStyle = noFontPad
                        ),
                        color = BurstColors.OnSurface
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(BurstColors.SurfaceLow)
                            .border(0.75.dp, BurstColors.SubtleHairline, CircleShape)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = WorkoutMath.summaryBadgeText(config),
                            style = TextStyle(
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = BurstColors.OnSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onOpenSounds),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(BurstColors.SurfaceLow)
                                .border(0.75.dp, BurstColors.SubtleHairline, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Workout sounds",
                                tint = BurstColors.Primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Live Color-Coded Interval Rhythm Bar
            WorkoutRhythmBar(config = config)
        }

        HorizontalDivider(thickness = 0.75.dp, color = BurstColors.SubtleHairline)

        // Clickable Per-Set Exercises Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onOpenExercises)
                .padding(horizontal = 16.dp, vertical = if (compact) 9.dp else 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                contentDescription = null,
                tint = if (activeExercises.isNotEmpty()) BurstColors.Primary else BurstColors.OnSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (activeExercises.isNotEmpty()) {
                    "Exercises · ${activeExercises.joinToString(", ")}"
                } else {
                    "Add set exercises (optional)"
                },
                fontSize = 12.5.sp,
                fontWeight = if (activeExercises.isNotEmpty()) FontWeight.SemiBold else FontWeight.Medium,
                color = if (activeExercises.isNotEmpty()) BurstColors.OnSurface else BurstColors.OnSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Edit set exercises",
                tint = BurstColors.Outline,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun WorkoutRhythmBar(config: WorkoutConfig) {
    val displayCycles = config.cycles.coerceAtMost(4)
    val displaySets = config.sets.coerceAtMost(6)

    val rawWork = config.workSec.coerceAtLeast(1).toFloat()
    val rawRest = config.restSec.coerceAtLeast(0).toFloat()
    val maxPair = maxOf(rawWork, rawRest, 1f)
    val workWeight = rawWork.coerceAtLeast(maxPair * 0.14f)
    val restWeight = if (rawRest > 0f) rawRest.coerceAtLeast(maxPair * 0.14f) else 0f

    val singleCycleWeight = (displaySets * workWeight + (displaySets - 1).coerceAtLeast(0) * restWeight)
        .coerceAtLeast(1f)
    val totalCyclesWeight = singleCycleWeight * displayCycles
    val prepWeight = if (config.prepSec > 0) {
        config.prepSec.toFloat().coerceIn(totalCyclesWeight * 0.04f, totalCyclesWeight * 0.25f)
    } else {
        0f
    }
    val cycleRestWeight = if (displayCycles > 1 && config.cycleRestSec > 0) {
        config.cycleRestSec.toFloat().coerceIn(singleCycleWeight * 0.08f, singleCycleWeight * 0.75f)
    } else {
        0f
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (prepWeight > 0f) {
            Box(
                modifier = Modifier
                    .weight(prepWeight)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(BurstColors.Secondary)
            )
        }

        for (c in 0 until displayCycles) {
            Row(
                modifier = Modifier.weight(singleCycleWeight),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (s in 0 until displaySets) {
                    Box(
                        modifier = Modifier
                            .weight(workWeight)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(BurstColors.Primary)
                    )
                    if (s < displaySets - 1 && restWeight > 0f) {
                        Box(
                            modifier = Modifier
                                .weight(restWeight)
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(BurstColors.Tertiary)
                        )
                    }
                }
            }
            if (c < displayCycles - 1 && cycleRestWeight > 0f) {
                Box(
                    modifier = Modifier
                        .weight(cycleRestWeight)
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(BurstColors.Tertiary.copy(alpha = 0.4f))
                )
            }
        }
    }
}

@Composable
private fun WorkoutTileGrid(
    config: WorkoutConfig,
    clockFont: FontFamily,
    compact: Boolean,
    onConfigChange: (WorkoutConfig) -> Unit,
    onTapField: (WorkoutTileField) -> Unit
) {
    val gap = if (compact) 8.dp else 10.dp

    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        // Row 1: WORK | REST
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            SculptedStepperTile(
                label = "WORK",
                valueText = WorkoutMath.formatCompactDuration(config.workSec),
                dotColor = BurstColors.Primary,
                buttonBg = BurstColors.PrimaryFixed,
                buttonTint = BurstColors.OnPrimaryFixedVariant,
                showTapUnderline = true,
                clockFont = clockFont,
                compact = compact,
                onTapValue = { onTapField(WorkoutTileField.WORK) },
                onDecrement = {
                    val next = WorkoutMath.stepIncrementSeconds(config.workSec, -1)
                        .coerceAtLeast(WorkoutMath.MIN_WORK_SEC)
                    onConfigChange(config.copy(workSec = next))
                },
                onIncrement = {
                    val next = WorkoutMath.stepIncrementSeconds(config.workSec, +1)
                    onConfigChange(config.copy(workSec = next))
                },
                modifier = Modifier.weight(1f)
            )
            SculptedStepperTile(
                label = "REST",
                valueText = WorkoutMath.formatCompactDuration(config.restSec),
                dotColor = BurstColors.Tertiary,
                buttonBg = BurstColors.TertiaryFixed,
                buttonTint = BurstColors.Tertiary,
                showTapUnderline = false,
                clockFont = clockFont,
                compact = compact,
                onTapValue = { onTapField(WorkoutTileField.REST) },
                onDecrement = {
                    val next = WorkoutMath.stepIncrementSeconds(config.restSec, -1)
                    onConfigChange(config.copy(restSec = next))
                },
                onIncrement = {
                    val next = WorkoutMath.stepIncrementSeconds(config.restSec, +1)
                    onConfigChange(config.copy(restSec = next))
                },
                modifier = Modifier.weight(1f)
            )
        }

        // Row 2: SETS | CYCLES
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            SculptedStepperTile(
                label = "SETS",
                valueText = config.sets.toString(),
                dotColor = null,
                buttonBg = BurstColors.SurfaceLow,
                buttonTint = BurstColors.OnSurface,
                showTapUnderline = false,
                clockFont = clockFont,
                compact = compact,
                onTapValue = { onTapField(WorkoutTileField.SETS) },
                onDecrement = {
                    onConfigChange(config.copy(sets = (config.sets - 1).coerceAtLeast(WorkoutMath.MIN_SETS)))
                },
                onIncrement = {
                    onConfigChange(config.copy(sets = (config.sets + 1).coerceAtMost(WorkoutMath.MAX_SETS)))
                },
                modifier = Modifier.weight(1f)
            )
            SculptedStepperTile(
                label = "CYCLES",
                valueText = config.cycles.toString(),
                dotColor = null,
                buttonBg = BurstColors.SurfaceLow,
                buttonTint = BurstColors.OnSurface,
                showTapUnderline = false,
                clockFont = clockFont,
                compact = compact,
                onTapValue = { onTapField(WorkoutTileField.CYCLES) },
                onDecrement = {
                    onConfigChange(config.copy(cycles = (config.cycles - 1).coerceAtLeast(WorkoutMath.MIN_CYCLES)))
                },
                onIncrement = {
                    onConfigChange(config.copy(cycles = (config.cycles + 1).coerceAtMost(WorkoutMath.MAX_CYCLES)))
                },
                modifier = Modifier.weight(1f)
            )
        }

        // Row 3: PREP | CYCLE REST
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            SculptedStepperTile(
                label = "PREP",
                valueText = WorkoutMath.formatCompactDuration(config.prepSec),
                dotColor = BurstColors.Secondary,
                buttonBg = BurstColors.SecondaryFixed,
                buttonTint = BurstColors.Secondary,
                showTapUnderline = false,
                clockFont = clockFont,
                compact = compact,
                onTapValue = { onTapField(WorkoutTileField.PREP) },
                onDecrement = {
                    val next = WorkoutMath.stepIncrementSeconds(config.prepSec, -1)
                    onConfigChange(config.copy(prepSec = next))
                },
                onIncrement = {
                    val next = WorkoutMath.stepIncrementSeconds(config.prepSec, +1)
                    onConfigChange(config.copy(prepSec = next))
                },
                modifier = Modifier.weight(1f)
            )
            SculptedStepperTile(
                label = "CYCLE REST",
                valueText = WorkoutMath.formatCompactDuration(config.cycleRestSec),
                dotColor = BurstColors.Tertiary,
                buttonBg = BurstColors.TertiaryFixed,
                buttonTint = BurstColors.Tertiary,
                showTapUnderline = false,
                clockFont = clockFont,
                compact = compact,
                dimmed = config.cycles <= 1,
                onTapValue = { onTapField(WorkoutTileField.CYCLE_REST) },
                onDecrement = {
                    val next = WorkoutMath.stepIncrementSeconds(config.cycleRestSec, -1)
                    onConfigChange(config.copy(cycleRestSec = next))
                },
                onIncrement = {
                    val next = WorkoutMath.stepIncrementSeconds(config.cycleRestSec, +1)
                    onConfigChange(config.copy(cycleRestSec = next))
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SculptedStepperTile(
    label: String,
    valueText: String,
    dotColor: Color?,
    buttonBg: Color,
    buttonTint: Color,
    showTapUnderline: Boolean,
    clockFont: FontFamily,
    compact: Boolean,
    dimmed: Boolean = false,
    onTapValue: () -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val shape = RoundedCornerShape(if (compact) 18.dp else 22.dp)
    val noFontPad = remember { PlatformTextStyle(includeFontPadding = false) }
    val btnSize: Dp = if (compact) 32.dp else 36.dp

    Column(
        modifier = modifier
            .alpha(if (dimmed) 0.55f else 1f)
            .clip(shape)
            .background(BurstColors.SurfaceLowest)
            .border(1.dp, BurstColors.SubtleHairline, shape)
            .padding(horizontal = if (compact) 12.dp else 14.dp, vertical = if (compact) 10.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.9.sp,
                color = BurstColors.OnSurfaceVariant,
                maxLines = 1
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClick = onTapValue)
                    .padding(horizontal = 2.dp, vertical = 2.dp)
            ) {
                Text(
                    text = valueText,
                    style = TextStyle(
                        fontFamily = clockFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 22.sp else 26.sp,
                        letterSpacing = (-0.5).sp,
                        fontFeatureSettings = "tnum",
                        platformStyle = noFontPad
                    ),
                    color = BurstColors.OnSurface,
                    maxLines = 1
                )
                if (showTapUnderline) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(BurstColors.PrimaryFixed)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(btnSize)
                        .clip(CircleShape)
                        .background(buttonBg)
                        .clickable(role = Role.Button) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onDecrement()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease $label",
                        tint = buttonTint,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(btnSize)
                        .clip(CircleShape)
                        .background(buttonBg)
                        .clickable(role = Role.Button) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onIncrement()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase $label",
                        tint = buttonTint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StartWorkoutButton(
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
            .fillMaxWidth()
            .height(if (compact) 44.dp else 52.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = BurstColors.Primary,
            contentColor = Color.White
        )
    ) {
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Start Workout",
            fontSize = if (compact) 14.sp else 15.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun WorkoutTemplateStrip(
    templates: List<WorkoutConfig>,
    activeName: String,
    onSelectTemplate: (WorkoutConfig) -> Unit,
    onSaveNew: () -> Unit,
    onManageTemplates: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            templates.forEach { template ->
                val isSelected = template.name == activeName
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) BurstColors.PrimaryFixed else BurstColors.SurfaceLowest)
                        .border(
                            1.dp,
                            if (isSelected) BurstColors.Primary.copy(alpha = 0.45f) else BurstColors.SubtleHairline,
                            CircleShape
                        )
                        .clickable(role = Role.Button) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onSelectTemplate(template)
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = template.name,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) BurstColors.OnPrimaryFixed else BurstColors.OnSurface,
                        maxLines = 1
                    )
                }
            }

            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(BurstColors.SurfaceLowest)
                    .border(1.dp, BurstColors.SubtleHairline, CircleShape)
                    .clickable(role = Role.Button, onClick = onSaveNew)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+ Save",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BurstColors.OnSurfaceVariant
                )
            }
        }

        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(BurstColors.SurfaceLow)
                .clickable(role = Role.Button, onClick = onManageTemplates),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Manage workout templates",
                tint = BurstColors.OnSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

// =============================================================================
// Active Workout Runner (Centerpiece Horological Instrument Card)
// =============================================================================

@Composable
private fun WorkoutRunnerContent(
    runState: WorkoutRunState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onSkipPhase: () -> Unit,
    onRestartSet: () -> Unit,
    onStop: () -> Unit,
    onRepeat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    var keepAwake by rememberSaveable { mutableStateOf(true) }
    var showStopConfirm by rememberSaveable { mutableStateOf(false) }

    // Keep screen awake while workout is actively running and Awake chip is toggled on
    DisposableEffect(keepAwake, runState.isComplete) {
        val window = context.findActivity()?.window
        val shouldKeepOn = keepAwake && !runState.isComplete
        if (shouldKeepOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val clockFont = BurstFonts.rememberExpressiveClockFont(weight = 680, width = 108f)
    val snap = runState.snapshot

    if (runState.isComplete || snap == null) {
        WorkoutCompleteScreen(
            config = runState.config,
            clockFont = clockFont,
            onRepeat = onRepeat,
            onDone = onStop,
            modifier = modifier
        )
        return
    }

    val step = snap.step
    val phaseAccent = when (step.phase) {
        WorkoutPhaseType.WORK -> BurstColors.Primary
        WorkoutPhaseType.PREP -> BurstColors.Secondary
        WorkoutPhaseType.REST, WorkoutPhaseType.CYCLE_REST -> BurstColors.Tertiary
        WorkoutPhaseType.COMPLETE -> BurstColors.EmeraldIcon
    }
    val phaseOnAccent = when (step.phase) {
        WorkoutPhaseType.WORK -> BurstColors.OnPrimary
        WorkoutPhaseType.PREP -> BurstColors.OnSecondary
        WorkoutPhaseType.REST, WorkoutPhaseType.CYCLE_REST -> BurstColors.OnTertiary
        WorkoutPhaseType.COMPLETE -> BurstColors.OnPrimary
    }
    val phaseTint = when (step.phase) {
        WorkoutPhaseType.WORK -> BurstColors.PrimaryFixed
        WorkoutPhaseType.PREP -> BurstColors.SecondaryFixed
        WorkoutPhaseType.REST, WorkoutPhaseType.CYCLE_REST -> BurstColors.TertiaryFixed
        WorkoutPhaseType.COMPLETE -> BurstColors.EmeraldTint
    }
    val phaseOnTint = when (step.phase) {
        WorkoutPhaseType.WORK -> BurstColors.OnPrimaryFixed
        WorkoutPhaseType.PREP -> BurstColors.OnSecondaryFixed
        WorkoutPhaseType.REST, WorkoutPhaseType.CYCLE_REST -> BurstColors.OnTertiaryFixed
        WorkoutPhaseType.COMPLETE -> BurstColors.EmeraldInk
    }

    val nextLabel = remember(snap.nextStep, snap.nextWorkExercise) {
        val next = snap.nextStep
        when {
            next == null -> "Final interval"
            next.phase == WorkoutPhaseType.WORK -> {
                val ex = next.exerciseName.ifBlank { "Set ${next.setIndex}" }
                "Next: Work ${WorkoutMath.formatCompactDuration(next.durationSec)} · $ex"
            }
            next.phase == WorkoutPhaseType.REST -> {
                val base = "Next: Rest ${WorkoutMath.formatCompactDuration(next.durationSec)}"
                if (snap.nextWorkExercise.isNotBlank()) "$base · ${snap.nextWorkExercise}" else base
            }
            next.phase == WorkoutPhaseType.CYCLE_REST -> {
                val base = "Next: Cycle Rest ${WorkoutMath.formatCompactDuration(next.durationSec)}"
                if (snap.nextWorkExercise.isNotBlank()) "$base · ${snap.nextWorkExercise}" else base
            }
            else -> "Next: ${next.phase.label}"
        }
    }

    val totalRemainingMs = (snap.totalDurationMs - snap.totalElapsedMs).coerceAtLeast(0L)

    val headerTitle = if (step.totalCycles > 1) {
        "${runState.config.name} · Cycle ${step.cycleIndex} of ${step.totalCycles}"
    } else {
        runState.config.name
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(BurstColors.Surface)
    ) {
        val windowLayout = AdaptiveLayoutMath.resolveWindowLayout(maxWidth.value, maxHeight.value)
        val isWide = windowLayout.isWideHorizontal

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    WorkoutHorologicalDial(
                        progress = snap.stepProgressFraction,
                        accentColor = phaseAccent,
                        pillBg = phaseTint,
                        pillInk = phaseOnTint,
                        phaseLabel = step.phase.label,
                        exerciseName = if (step.phase == WorkoutPhaseType.WORK) step.exerciseName else "",
                        countdownText = TimerMath.formatCountdown(snap.stepRemainingMs),
                        setLabel = "Set ${step.setIndex} of ${step.totalSets}",
                        clockFont = clockFont,
                        dialSize = minOf(268.dp, this@BoxWithConstraints.maxHeight - 36.dp).coerceAtLeast(180.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WorkoutRunnerTopBar(
                            title = headerTitle,
                            keepAwake = keepAwake,
                            onToggleAwake = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                val next = !keepAwake
                                keepAwake = next
                                Toast.makeText(
                                    context,
                                    if (next) "Screen will stay awake" else "Screen can sleep",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onRequestClose = { showStopConfirm = true }
                        )
                        WorkoutLiveRhythmProgressRow(
                            steps = runState.steps,
                            currentStepIndex = step.index,
                            currentStepElapsedFraction = 1f - snap.stepProgressFraction,
                            totalRemainingMs = totalRemainingMs
                        )
                    }

                    Text(
                        text = nextLabel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = BurstColors.OnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    WorkoutControlDock(
                        isPaused = runState.isPaused,
                        accentColor = phaseAccent,
                        onAccentColor = phaseOnAccent,
                        onRestartSet = onRestartSet,
                        onTogglePause = { if (runState.isPaused) onResume() else onPause() },
                        onSkipPhase = onSkipPhase
                    )
                }
            }
        } else {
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
                        .padding(horizontal = hPad)
                        .padding(top = 10.dp, bottom = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        WorkoutRunnerTopBar(
                            title = headerTitle,
                            keepAwake = keepAwake,
                            onToggleAwake = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                val next = !keepAwake
                                keepAwake = next
                                Toast.makeText(
                                    context,
                                    if (next) "Screen will stay awake" else "Screen can sleep",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onRequestClose = { showStopConfirm = true }
                        )
                        WorkoutLiveRhythmProgressRow(
                            steps = runState.steps,
                            currentStepIndex = step.index,
                            currentStepElapsedFraction = 1f - snap.stepProgressFraction,
                            totalRemainingMs = totalRemainingMs
                        )
                    }

                    // Floating 60-tick horological dial directly on BurstColors.Surface
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val dialSize = minOf(316.dp, maxWidth - 8.dp, maxHeight - 8.dp).coerceAtLeast(200.dp)
                        WorkoutHorologicalDial(
                            progress = snap.stepProgressFraction,
                            accentColor = phaseAccent,
                            pillBg = phaseTint,
                            pillInk = phaseOnTint,
                            phaseLabel = step.phase.label,
                            exerciseName = if (step.phase == WorkoutPhaseType.WORK) step.exerciseName else "",
                            countdownText = TimerMath.formatCountdown(snap.stepRemainingMs),
                            setLabel = "Set ${step.setIndex} of ${step.totalSets}",
                            clockFont = clockFont,
                            dialSize = dialSize
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Text(
                            text = nextLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = BurstColors.OnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        WorkoutControlDock(
                            isPaused = runState.isPaused,
                            accentColor = phaseAccent,
                            onAccentColor = phaseOnAccent,
                            onRestartSet = onRestartSet,
                            onTogglePause = { if (runState.isPaused) onResume() else onPause() },
                            onSkipPhase = onSkipPhase
                        )
                    }
                }
            }
        }
    }

    if (showStopConfirm) {
        BurstConfirmDialog(
            title = "End workout?",
            message = "Your current progress will be stopped and you'll return to the builder.",
            confirmLabel = "End Workout",
            dismissLabel = "Keep Going",
            destructive = true,
            onConfirm = {
                showStopConfirm = false
                onStop()
            },
            onDismiss = { showStopConfirm = false }
        )
    }
}

@Composable
private fun WorkoutRunnerTopBar(
    title: String,
    keepAwake: Boolean,
    onToggleAwake: () -> Unit,
    onRequestClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.3).sp,
            color = BurstColors.OnSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Switch, onClick = onToggleAwake),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (keepAwake) BurstColors.SecondaryFixed else BurstColors.SurfaceLow),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = if (keepAwake) "Keep screen awake enabled" else "Keep screen awake disabled",
                        tint = if (keepAwake) BurstColors.Secondary else BurstColors.OnSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onRequestClose),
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
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "End workout",
                        tint = BurstColors.OnSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkoutHorologicalDial(
    progress: Float,
    accentColor: Color,
    pillBg: Color,
    pillInk: Color,
    phaseLabel: String,
    exerciseName: String,
    countdownText: String,
    setLabel: String,
    clockFont: FontFamily,
    dialSize: Dp
) {
    val trackColor = BurstColors.SurfaceContainer
    val tickColor = BurstColors.Outline.copy(alpha = 0.35f)
    val majorTickColor = BurstColors.Outline.copy(alpha = 0.6f)
    val noFontPad = remember { PlatformTextStyle(includeFontPadding = false) }
    val isCompactDial = dialSize < 220.dp

    Box(
        modifier = Modifier.size(dialSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeW = (if (isCompactDial) 11.dp else 14.dp).toPx()
            val outerR = size.minDimension / 2f
            val tickOuter = outerR - 2.dp.toPx()
            val tickInnerMinor = tickOuter - 6.dp.toPx()
            val tickInnerMajor = tickOuter - 10.dp.toPx()
            val cx = size.width / 2f
            val cy = size.height / 2f

            // 60-tick horological bezel
            for (i in 0 until 60) {
                val angle = (i * 6.0 - 90.0) * PI / 180.0
                val cosA = cos(angle).toFloat()
                val sinA = sin(angle).toFloat()
                val isMajor = i % 5 == 0
                val inner = if (isMajor) tickInnerMajor else tickInnerMinor
                drawLine(
                    color = if (isMajor) majorTickColor else tickColor,
                    start = Offset(cx + cosA * inner, cy + sinA * inner),
                    end = Offset(cx + cosA * tickOuter, cy + sinA * tickOuter),
                    strokeWidth = (if (isMajor) 1.6.dp else 0.9.dp).toPx(),
                    cap = StrokeCap.Round
                )
            }

            val arcInset = 16.dp.toPx() + strokeW / 2f
            val arcSize = Size(size.width - arcInset * 2, size.height - arcInset * 2)
            val topLeft = Offset(arcInset, arcInset)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            val sweep = (progress * 360f).coerceIn(0f, 360f)
            if (sweep > 0f) {
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isCompactDial) 3.dp else 5.dp),
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(pillBg)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = phaseLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.9.sp,
                    color = pillInk
                )
            }

            if (exerciseName.isNotBlank()) {
                Text(
                    text = exerciseName,
                    fontSize = if (isCompactDial) 14.sp else 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BurstColors.OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = countdownText,
                style = TextStyle(
                    fontFamily = clockFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompactDial) 40.sp else 52.sp,
                    letterSpacing = (-1.5).sp,
                    fontFeatureSettings = "tnum",
                    platformStyle = noFontPad
                ),
                color = BurstColors.OnSurface,
                maxLines = 1
            )

            Text(
                text = setLabel,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                color = BurstColors.OnSurfaceVariant
            )
        }
    }
}

/**
 * Single unified full-workout progress bar using the exact same per-phase proportional colors
 * as the Workout Builder's rhythm bar, paired with total remaining workout time.
 */
@Composable
private fun WorkoutLiveRhythmProgressRow(
    steps: List<com.roiguri.burstalarm.model.WorkoutStep>,
    currentStepIndex: Int,
    currentStepElapsedFraction: Float,
    totalRemainingMs: Long
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(8.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val maxSec = steps.maxOfOrNull { it.durationSec }?.coerceAtLeast(1)?.toFloat() ?: 1f
            steps.forEachIndexed { idx, s ->
                val w = s.durationSec.toFloat().coerceAtLeast(maxSec * 0.14f)
                val phaseColor = when (s.phase) {
                    WorkoutPhaseType.PREP -> BurstColors.Secondary
                    WorkoutPhaseType.WORK -> BurstColors.Primary
                    WorkoutPhaseType.REST -> BurstColors.Tertiary
                    WorkoutPhaseType.CYCLE_REST -> BurstColors.Tertiary.copy(alpha = 0.55f)
                    WorkoutPhaseType.COMPLETE -> BurstColors.EmeraldIcon
                }
                val mutedColor = phaseColor.copy(alpha = 0.20f)

                when {
                    idx < currentStepIndex -> {
                        Box(
                            modifier = Modifier
                                .weight(w)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(phaseColor)
                        )
                    }
                    idx == currentStepIndex -> {
                        val fill = currentStepElapsedFraction.coerceIn(0.06f, 1f)
                        Box(
                            modifier = Modifier
                                .weight(w)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(mutedColor)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fill)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(phaseColor)
                            )
                        }
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .weight(w)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(mutedColor)
                        )
                    }
                }
            }
        }

        Text(
            text = "${TimerMath.formatCountdown(totalRemainingMs)} left",
            style = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                fontFeatureSettings = "tnum"
            ),
            color = BurstColors.OnSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun WorkoutControlDock(
    isPaused: Boolean,
    accentColor: Color,
    onAccentColor: Color,
    onRestartSet: () -> Unit,
    onTogglePause: () -> Unit,
    onSkipPhase: () -> Unit
) {
    val view = LocalView.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(BurstColors.SurfaceLowest)
                .border(1.dp, BurstColors.SubtleHairline, CircleShape)
                .clickable(role = Role.Button) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onRestartSet()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Restart current phase",
                tint = BurstColors.OnSurface,
                modifier = Modifier.size(22.dp)
            )
        }

        Button(
            onClick = {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onTogglePause()
            },
            modifier = Modifier
                .widthIn(min = 160.dp)
                .height(54.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = accentColor,
                contentColor = onAccentColor
            )
        ) {
            Icon(
                imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isPaused) "Resume" else "Pause",
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(BurstColors.SurfaceLowest)
                .border(1.dp, BurstColors.SubtleHairline, CircleShape)
                .clickable(role = Role.Button) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onSkipPhase()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Skip phase",
                tint = BurstColors.OnSurface,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun WorkoutCompleteScreen(
    config: WorkoutConfig,
    clockFont: FontFamily,
    onRepeat: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalStr = WorkoutMath.formatTotalDuration(WorkoutMath.totalDurationSeconds(config))
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BurstColors.Surface)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(BurstColors.SurfaceLowest)
                .border(1.dp, BurstColors.EmeraldBorder, RoundedCornerShape(28.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(BurstColors.EmeraldTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = BurstColors.EmeraldIcon,
                    modifier = Modifier.size(34.dp)
                )
            }
            Text(
                text = "Workout Complete",
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = BurstColors.OnSurface
            )
            Text(
                text = totalStr,
                style = TextStyle(
                    fontFamily = clockFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 44.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = BurstColors.EmeraldIcon
            )
            Text(
                text = "${config.name} · ${WorkoutMath.summaryBadgeText(config)}",
                fontSize = 13.5.sp,
                color = BurstColors.OnSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onRepeat,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BurstColors.SurfaceContainer,
                        contentColor = BurstColors.OnSurface
                    )
                ) {
                    Text("Repeat", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = onDone,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BurstColors.Primary,
                        contentColor = Color.White
                    )
                ) {
                    Text("Done", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
