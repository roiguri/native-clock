package com.roiguri.burstalarm.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.roiguri.burstalarm.alarm.AlarmPermissionHelper
import com.roiguri.burstalarm.model.AlarmCluster
import com.roiguri.burstalarm.model.DialGestureMode
import com.roiguri.burstalarm.model.DialState
import com.roiguri.burstalarm.model.TimeFormatMode
import com.roiguri.burstalarm.ui.alarms.AlarmsScreen
import com.roiguri.burstalarm.ui.alarms.BurstsSheet
import com.roiguri.burstalarm.ui.alarms.PolarDialMath
import com.roiguri.burstalarm.ui.alarms.PresetsSheet
import com.roiguri.burstalarm.ui.theme.AppThemeMode
import com.roiguri.burstalarm.ui.theme.BurstAlarmTheme
import com.roiguri.burstalarm.ui.theme.BurstColors
import com.roiguri.burstalarm.ui.theme.LocalIs24Hour
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

private data class PendingOverlapConflict(
    val incomingMinutes: List<Int>,
    val intervalMin: Int,
    val overlappingClusters: List<AlarmCluster>,
    val collidingMinutes: Set<Int>,
    val editingClusterId: Long? = null,
    val label: String = ""
)

@Composable
fun BurstApp(
    viewModel: BurstViewModel = viewModel()
) {
    val clusters by viewModel.clusters.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()

    val showImUpButton = prefs.showImUpButton
    val maxBurstAlarms = prefs.maxBurstAlarms
    val presetSlots = prefs.presetSlots

    var dialState by remember { mutableStateOf(prefs.toDialState()) }
    var hasHydratedDial by remember { mutableStateOf(false) }

    // Hydrate dial once persisted DataStore preferences load
    LaunchedEffect(prefs.lastDialStartMin, prefs.lastDialDurationMin, prefs.lastDialIntervalMin, prefs.hasSeededInitialData) {
        if (!hasHydratedDial && dialState.gesture == DialGestureMode.IDLE) {
            dialState = prefs.toDialState()
            if (prefs.hasSeededInitialData) {
                hasHydratedDial = true
            }
        }
    }

    // Persist dial position cleanly once a gesture or edit settles
    LaunchedEffect(dialState.startMin, dialState.durationMin, dialState.intervalMin, dialState.gesture) {
        if (hasHydratedDial && dialState.gesture == DialGestureMode.IDLE) {
            if (
                dialState.startMin != prefs.lastDialStartMin ||
                dialState.durationMin != prefs.lastDialDurationMin ||
                dialState.intervalMin != prefs.lastDialIntervalMin
            ) {
                delay(250L)
                viewModel.saveDialPosition(dialState)
            }
        }
    }

    var armConfirmationText by remember { mutableStateOf<String?>(null) }
    var armFeedbackIsWarning by remember { mutableStateOf(false) }
    var showBurstsSheet by remember { mutableStateOf(false) }
    var showPresetsSheet by remember { mutableStateOf(false) }
    var presetsInitialSlot by remember { mutableStateOf(0) }
    var showDialSettingsSheet by remember { mutableStateOf(false) }
    var pendingOverlap by remember { mutableStateOf<PendingOverlapConflict?>(null) }
    var editingClusterId by remember { mutableStateOf<Long?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var permissionStatus by remember { mutableStateOf(AlarmPermissionHelper.check(context)) }
    var hasRequestedNotifRuntime by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionStatus = AlarmPermissionHelper.check(context)
        if (!granted) {
            hasRequestedNotifRuntime = true
        }
    }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val pickedUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (pickedUri != null) {
                val title = runCatching {
                    RingtoneManager.getRingtone(context, pickedUri)?.getTitle(context)
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Custom alarm"
                viewModel.setAlarmSound(pickedUri.toString(), title)
            } else {
                viewModel.setAlarmSound("", "Default alarm")
            }
        }
    }

    var nowDayOfWeek by remember {
        mutableStateOf(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))
    }
    var nowMinuteOfDay by remember {
        val c = Calendar.getInstance()
        mutableStateOf(c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE))
    }

    LaunchedEffect(Unit) {
        while (true) {
            val c = Calendar.getInstance()
            nowDayOfWeek = c.get(Calendar.DAY_OF_WEEK)
            nowMinuteOfDay = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
            val msIntoMinute = c.get(Calendar.SECOND) * 1000L + c.get(Calendar.MILLISECOND)
            delay((60_000L - msIntoMinute).coerceAtLeast(500L))
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionStatus = AlarmPermissionHelper.check(context)
                val c = Calendar.getInstance()
                nowDayOfWeek = c.get(Calendar.DAY_OF_WEEK)
                nowMinuteOfDay = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val is24Hour = LocalIs24Hour.current
    val activeClusters = clusters.filter { !it.isArchived }
    val archivedClusters = clusters.filter { it.isArchived }
    val editingCluster = editingClusterId?.let { id -> activeClusters.find { it.id == id } }
    val editingSummary = editingCluster?.let { c ->
        if (c.isBurst) {
            "${PolarDialMath.formatTime(c.firstMinute, is24Hour)} → ${PolarDialMath.formatTime(c.lastMinute, is24Hour)}"
        } else {
            PolarDialMath.formatTime(c.firstMinute, is24Hour)
        }
    }

    val nextSummary = remember(activeClusters, nowDayOfWeek, nowMinuteOfDay, is24Hour) {
        var minDelta = Int.MAX_VALUE
        var bestMin = -1
        for (cluster in activeClusters) {
            if (!cluster.isEnabled) continue
            for (inst in cluster.instances) {
                if (!inst.isEnabled) continue
                val d = PolarDialMath.minutesUntilNextOccurrence(
                    minuteOfDay = inst.minuteOfDay,
                    repeatDays = cluster.repeatDays,
                    nowDayOfWeek = nowDayOfWeek,
                    nowMinuteOfDay = nowMinuteOfDay
                )
                if (d < minDelta) {
                    minDelta = d
                    bestMin = inst.minuteOfDay
                }
            }
        }
        if (bestMin < 0) {
            "No active alarms"
        } else {
            PolarDialMath.formatNextAlarmSummary(
                targetMinuteOfDay = bestMin,
                deltaMinutes = minDelta,
                nowDayOfWeek = nowDayOfWeek,
                nowMinuteOfDay = nowMinuteOfDay,
                is24Hour = is24Hour
            )
        }
    }

    Scaffold(
        containerColor = BurstColors.Surface
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AlarmsScreen(
                        dialState = dialState,
                        maxBurstAlarms = maxBurstAlarms,
                        armConfirmationText = armConfirmationText,
                        armFeedbackIsWarning = armFeedbackIsWarning,
                        nowMinuteOfDay = nowMinuteOfDay,
                        activeCount = activeClusters.count { it.isEnabled && it.enabledCount > 0 },
                        nextAlarmSummary = nextSummary,
                        permissionStatus = permissionStatus,
                        editingSummary = editingSummary,
                        onCancelEdit = { editingClusterId = null },
                        onFixPermission = {
                            when {
                                !permissionStatus.notificationsGranted -> {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasRequestedNotifRuntime) {
                                        hasRequestedNotifRuntime = true
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        AlarmPermissionHelper.openNotificationSettings(context)
                                    }
                                }
                                !permissionStatus.exactAlarmGranted -> {
                                    AlarmPermissionHelper.openExactAlarmSettings(context)
                                }
                                !permissionStatus.fullScreenIntentGranted -> {
                                    AlarmPermissionHelper.openFullScreenIntentSettings(context)
                                }
                            }
                        },
                        presetSlots = presetSlots,
                        onDialStateChange = { dialState = it },
                        onToggleAmPm = {
                            dialState = dialState.copy(
                                startMin = PolarDialMath.mod1440(dialState.startMin + 720)
                            )
                        },
                        onCycleInterval = {
                            val steps = listOf(3, 5, 10)
                            val nextInt = steps[(steps.indexOf(dialState.intervalMin) + 1) % steps.size]
                            val currentCount = PolarDialMath.computeClusterAlarms(
                                dialState.startMin,
                                dialState.durationMin,
                                dialState.intervalMin
                            ).size.coerceAtMost(maxBurstAlarms)
                            val newDur = (currentCount - 1).coerceAtLeast(0) * nextInt
                            dialState = dialState.copy(intervalMin = nextInt, durationMin = newDur)
                        },
                        onAdjustBurstCount = { delta ->
                            val currentCount = PolarDialMath.computeClusterAlarms(
                                dialState.startMin,
                                dialState.durationMin,
                                dialState.intervalMin
                            ).size
                            val nextCount = (currentCount + delta).coerceIn(1, maxBurstAlarms)
                            val newDur = (nextCount - 1) * dialState.intervalMin
                            dialState = dialState.copy(durationMin = newDur)
                        },
                        onNudgeStart = { delta ->
                            dialState = dialState.copy(
                                startMin = PolarDialMath.mod1440(dialState.startMin + delta)
                            )
                        },
                        onArmDial = {
                            val alarmMins = PolarDialMath.computeClusterAlarms(
                                dialState.startMin,
                                dialState.durationMin,
                                dialState.intervalMin
                            )
                            val activeEdit = editingCluster
                            if (activeEdit != null) {
                                // Editing an existing cluster in place: check overlaps against *other* enabled clusters
                                val overlapping = activeClusters.filter { existing ->
                                    existing.id != activeEdit.id &&
                                        existing.isEnabled &&
                                        PolarDialMath.repeatDaysCanCollide(existing.repeatDays, activeEdit.repeatDays) &&
                                        PolarDialMath.burstsOverlap(
                                            existing.instances.filter { it.isEnabled }.map { it.minuteOfDay },
                                            alarmMins
                                        )
                                }
                                if (overlapping.isNotEmpty()) {
                                    val existingEnabledMins = overlapping
                                        .flatMap { it.instances }
                                        .filter { it.isEnabled }
                                        .map { it.minuteOfDay }
                                        .toSet()
                                    val collisions = PolarDialMath.collidingMinutes(existingEnabledMins, alarmMins)
                                    pendingOverlap = PendingOverlapConflict(
                                        incomingMinutes = alarmMins,
                                        intervalMin = dialState.intervalMin,
                                        overlappingClusters = overlapping,
                                        collidingMinutes = collisions,
                                        editingClusterId = activeEdit.id
                                    )
                                } else {
                                    viewModel.updateClusterSchedule(
                                        clusterId = activeEdit.id,
                                        startMin = alarmMins.first(),
                                        intervalMin = dialState.intervalMin,
                                        minutes = alarmMins
                                    )
                                    editingClusterId = null
                                    val label = "Updated"
                                    scope.launch {
                                        armFeedbackIsWarning = false
                                        armConfirmationText = label
                                        delay(1500L)
                                        if (armConfirmationText == label) armConfirmationText = null
                                    }
                                }
                                return@AlarmsScreen
                            }
                            val exactMatch = activeClusters.find { existing ->
                                existing.startTimeMinutes == alarmMins.first() &&
                                    existing.intervalMinutes == dialState.intervalMin &&
                                    existing.instances.size == alarmMins.size
                            }
                            when {
                                exactMatch != null && exactMatch.isEnabled -> {
                                    val label = "Already Armed · ${PolarDialMath.formatTime(alarmMins.first(), is24Hour)}"
                                    scope.launch {
                                        armFeedbackIsWarning = true
                                        armConfirmationText = label
                                        delay(1500L)
                                        if (armConfirmationText == label) {
                                            armConfirmationText = null
                                            armFeedbackIsWarning = false
                                        }
                                    }
                                }
                                exactMatch != null && !exactMatch.isEnabled -> {
                                    // Re-enable the existing disabled burst instead of duplicating or blocking
                                    viewModel.reenableCluster(exactMatch)
                                    val label = if (alarmMins.size == 1) "Alarm Re-armed" else "${alarmMins.size} Alarms Re-armed"
                                    scope.launch {
                                        armFeedbackIsWarning = false
                                        armConfirmationText = label
                                        delay(1500L)
                                        if (armConfirmationText == label) armConfirmationText = null
                                    }
                                }
                                else -> {
                                    // Check for overlap against any enabled active cluster (T6 + repeatDays aware)
                                    val overlapping = activeClusters.filter { existing ->
                                        existing.isEnabled &&
                                            PolarDialMath.repeatDaysCanCollide(existing.repeatDays, emptySet()) &&
                                            PolarDialMath.burstsOverlap(
                                                existing.instances.filter { it.isEnabled }.map { it.minuteOfDay },
                                                alarmMins
                                            )
                                    }
                                    if (overlapping.isNotEmpty()) {
                                        val existingEnabledMins = overlapping
                                            .flatMap { it.instances }
                                            .filter { it.isEnabled }
                                            .map { it.minuteOfDay }
                                            .toSet()
                                        val collisions = PolarDialMath.collidingMinutes(existingEnabledMins, alarmMins)
                                        pendingOverlap = PendingOverlapConflict(
                                            incomingMinutes = alarmMins,
                                            intervalMin = dialState.intervalMin,
                                            overlappingClusters = overlapping,
                                            collidingMinutes = collisions,
                                            label = dialState.label
                                        )
                                    } else {
                                        viewModel.armNewCluster(
                                            startMin = alarmMins.first(),
                                            intervalMin = dialState.intervalMin,
                                            minutes = alarmMins,
                                            label = dialState.label
                                        )
                                        val label = if (alarmMins.size == 1) "Alarm Set" else "${alarmMins.size} Alarms Set"
                                        scope.launch {
                                            armFeedbackIsWarning = false
                                            armConfirmationText = label
                                            delay(1500L)
                                            if (armConfirmationText == label) armConfirmationText = null
                                        }
                                    }
                                }
                            }
                        },
                        onApplyPreset = { preset ->
                            // T1: Load preset onto dial and wait for user to confirm with Arm
                            val clampedCount = preset.count.coerceAtMost(maxBurstAlarms)
                            val newDur = (clampedCount - 1).coerceAtLeast(0) * preset.intervalMinutes
                            dialState = dialState.copy(
                                startMin = preset.startTimeMinutes,
                                intervalMin = preset.intervalMinutes,
                                durationMin = newDur,
                                label = preset.label
                            )
                        },
                        onTogglePinPresetSlot = { slotIdx ->
                            val nextPinned = viewModel.togglePinPresetSlot(slotIdx)
                            if (nextPinned != null) {
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (nextPinned) "Pinned Slot ${slotIdx + 1}" else "Unpinned Slot ${slotIdx + 1}"
                                    )
                                }
                            }
                        },
                        onOpenPresetsSheet = { slotIdx ->
                            presetsInitialSlot = slotIdx
                            showPresetsSheet = true
                        },
                        onOpenBurstsSheet = { showBurstsSheet = true },
                        onOpenDialSettings = { showDialSettingsSheet = true }
            )

            // Top-floating Snackbar so notifications never conflict with the bottom Arm CTA
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 62.dp, start = 16.dp, end = 16.dp)
            )
        }
    }

    if (showBurstsSheet) {
        BurstsSheet(
            activeClusters = activeClusters,
            archivedClusters = archivedClusters,
            nowMinuteOfDay = nowMinuteOfDay,
            onDismiss = { showBurstsSheet = false },
            onToggleCluster = { id ->
                clusters.find { it.id == id }?.let { viewModel.toggleCluster(it) }
            },
            onToggleInstance = { clusterId, instId ->
                val inst = clusters.find { it.id == clusterId }?.instances?.find { it.id == instId }
                if (inst != null) viewModel.toggleInstance(clusterId, inst.id, inst.isEnabled)
            },
            onToggleRepeatDay = { clusterId, calDay ->
                clusters.find { it.id == clusterId }?.let { viewModel.toggleRepeatDay(it, calDay) }
            },
            onToggleCascade = { id ->
                clusters.find { it.id == id }?.let { viewModel.toggleCascade(it) }
            },
            onUpdateClusterTime = { clusterId, newStartMin ->
                clusters.find { it.id == clusterId }?.let { viewModel.updateClusterTime(it, newStartMin) }
            },
            onEditOnDial = { id ->
                val target = clusters.find { it.id == id } ?: return@BurstsSheet
                val count = target.instances.size.coerceAtMost(maxBurstAlarms)
                val newDur = (count - 1).coerceAtLeast(0) * target.intervalMinutes
                editingClusterId = target.id
                dialState = dialState.copy(
                    startMin = target.firstMinute,
                    intervalMin = target.intervalMinutes,
                    durationMin = newDur
                )
                showBurstsSheet = false
            },
            onArchiveCluster = { id ->
                viewModel.archiveCluster(id)
            },
            onDeleteCluster = { id ->
                viewModel.deleteCluster(id)
            },
            onRearmCluster = { id ->
                viewModel.rearmArchivedCluster(id)
            }
        )
    }
    if (showPresetsSheet) {
        PresetsSheet(
            slots = presetSlots,
            currentDialState = dialState,
            maxBurstAlarms = maxBurstAlarms,
            initialExpandedSlot = presetsInitialSlot,
            onUpdateSlot = { slotIdx, updated ->
                viewModel.updatePresetSlot(slotIdx, updated)
            },
            onDismiss = { showPresetsSheet = false }
        )
    }

    if (showDialSettingsSheet) {
        DialSettingsSheet(
            showImUpButton = showImUpButton,
            maxBurstAlarms = maxBurstAlarms,
            themeMode = prefs.themeMode,
            timeFormatMode = prefs.timeFormatMode,
            alarmSoundTitle = prefs.alarmSoundTitle,
            onToggleShowImUpButton = { viewModel.setShowImUpButton(it) },
            onSelectMaxBurstAlarms = { newMax ->
                viewModel.setMaxBurstAlarms(newMax)
                val maxDur = (newMax - 1).coerceAtLeast(1) * dialState.intervalMin
                if (dialState.durationMin > maxDur) {
                    dialState = dialState.copy(durationMin = maxDur)
                }
            },
            onSelectThemeMode = { viewModel.setThemeMode(it) },
            onSelectTimeFormatMode = { viewModel.setTimeFormatMode(it) },
            onPickAlarmSound = {
                val existingUri = prefs.alarmSoundUri
                    .takeIf { it.isNotBlank() }
                    ?.let { runCatching { Uri.parse(it) }.getOrNull() }
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                val pickerIntent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Alarm Sound")
                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existingUri)
                }
                runCatching { ringtonePickerLauncher.launch(pickerIntent) }
            },
            onDismiss = { showDialSettingsSheet = false }
        )
    }

    val overlapConflict = pendingOverlap
    if (overlapConflict != null) {
        OverlapConflictSheet(
            conflict = overlapConflict,
            onReplaceExisting = {
                val replaceIds = overlapConflict.overlappingClusters.map { it.id }
                val editId = overlapConflict.editingClusterId
                if (editId != null) {
                    viewModel.updateClusterSchedule(
                        clusterId = editId,
                        startMin = overlapConflict.incomingMinutes.first(),
                        intervalMin = overlapConflict.intervalMin,
                        minutes = overlapConflict.incomingMinutes,
                        deleteOtherIds = replaceIds
                    )
                    editingClusterId = null
                } else {
                    viewModel.replaceClustersWithNew(
                        replaceIds = replaceIds,
                        startMin = overlapConflict.incomingMinutes.first(),
                        intervalMin = overlapConflict.intervalMin,
                        minutes = overlapConflict.incomingMinutes,
                        label = overlapConflict.label
                    )
                }
                pendingOverlap = null
                val label = if (editId != null) "Updated" else "Replaced · ${overlapConflict.incomingMinutes.size} Alarms Set"
                scope.launch {
                    armFeedbackIsWarning = false
                    armConfirmationText = label
                    delay(1500L)
                    if (armConfirmationText == label) armConfirmationText = null
                }
            },
            onKeepBothSkipCollisions = {
                val enabledFlags = overlapConflict.incomingMinutes.map { m ->
                    PolarDialMath.mod1440(m) !in overlapConflict.collidingMinutes
                }
                val enabledCount = enabledFlags.count { it }
                val editId = overlapConflict.editingClusterId
                if (editId != null) {
                    viewModel.updateClusterSchedule(
                        clusterId = editId,
                        startMin = overlapConflict.incomingMinutes.first(),
                        intervalMin = overlapConflict.intervalMin,
                        minutes = overlapConflict.incomingMinutes,
                        enabledFlags = enabledFlags
                    )
                    editingClusterId = null
                } else {
                    viewModel.armNewCluster(
                        startMin = overlapConflict.incomingMinutes.first(),
                        intervalMin = overlapConflict.intervalMin,
                        minutes = overlapConflict.incomingMinutes,
                        enabledFlags = enabledFlags,
                        label = overlapConflict.label
                    )
                }
                pendingOverlap = null
                val label = when {
                    editId != null -> "Updated"
                    overlapConflict.collidingMinutes.isNotEmpty() ->
                        "Armed $enabledCount · Skipped ${overlapConflict.collidingMinutes.size}"
                    else -> "Armed $enabledCount Alarms"
                }
                scope.launch {
                    armFeedbackIsWarning = false
                    armConfirmationText = label
                    delay(1500L)
                    if (armConfirmationText == label) armConfirmationText = null
                }
            },
            onDismiss = { pendingOverlap = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OverlapConflictSheet(
    conflict: PendingOverlapConflict,
    onReplaceExisting: () -> Unit,
    onKeepBothSkipCollisions: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val is24Hour = LocalIs24Hour.current
    val incomingRange = if (conflict.incomingMinutes.size > 1) {
        "${PolarDialMath.formatTime(conflict.incomingMinutes.first(), is24Hour)} → ${PolarDialMath.formatTime(conflict.incomingMinutes.last(), is24Hour)}"
    } else {
        PolarDialMath.formatTime(conflict.incomingMinutes.first(), is24Hour)
    }
    val existingSummary = conflict.overlappingClusters.joinToString(", ") { c ->
        if (c.isBurst) {
            "${PolarDialMath.formatTime(c.firstMinute, is24Hour)}→${PolarDialMath.formatTime(c.lastMinute, is24Hour)}"
        } else {
            PolarDialMath.formatTime(c.firstMinute, is24Hour)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BurstColors.Surface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Overlapping Burst",
                fontSize = 21.sp,
                fontWeight = FontWeight.SemiBold,
                color = BurstColors.OnSurface
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(BurstColors.SurfaceLowest)
                    .border(1.dp, BurstColors.SubtleHairline, RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "New: $incomingRange (${conflict.incomingMinutes.size}×${conflict.intervalMin}m)",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BurstColors.OnSurface
                )
                Text(
                    text = "Overlaps active: $existingSummary",
                    fontSize = 12.5.sp,
                    color = BurstColors.OnSurfaceVariant
                )
                if (conflict.collidingMinutes.isNotEmpty()) {
                    val collided = conflict.collidingMinutes.sorted().joinToString(", ") {
                        PolarDialMath.formatTime(it, is24Hour)
                    }
                    Text(
                        text = "Exact collisions: $collided",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = BurstColors.Primary
                    )
                }
            }

            Button(
                onClick = onReplaceExisting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BurstColors.Primary,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Replace existing ($existingSummary)",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Button(
                onClick = onKeepBothSkipCollisions,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BurstColors.SurfaceContainer,
                    contentColor = BurstColors.OnSurface
                )
            ) {
                val keepLabel = if (conflict.collidingMinutes.isNotEmpty()) {
                    "Keep both · skip ${conflict.collidingMinutes.size} colliding"
                } else {
                    "Keep both"
                }
                Text(
                    text = keepLabel,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Cancel",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = BurstColors.OnSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DialSettingsSheet(
    showImUpButton: Boolean,
    maxBurstAlarms: Int,
    themeMode: AppThemeMode,
    timeFormatMode: TimeFormatMode,
    alarmSoundTitle: String,
    onToggleShowImUpButton: (Boolean) -> Unit,
    onSelectMaxBurstAlarms: (Int) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectTimeFormatMode: (TimeFormatMode) -> Unit,
    onPickAlarmSound: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BurstColors.Surface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Dial Settings",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BurstColors.OnSurface
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(BurstColors.SurfaceHigh)
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 16.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "Done",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = BurstColors.OnSurface
                    )
                }
            }

            // Optional "I'm Up" Cascade button on Ringing screen (default OFF)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(BurstColors.SurfaceLowest)
                    .border(1.dp, BurstColors.SubtleHairline, RoundedCornerShape(24.dp))
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = "\"I'm Up\" Cascade Button",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.OnSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Show a dedicated 'I'm Up · Cancel Remaining' button on the ringing screen.",
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                        color = BurstColors.OnSurfaceVariant
                    )
                }
                Switch(
                    checked = showImUpButton,
                    onCheckedChange = onToggleShowImUpButton,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = BurstColors.Primary,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = BurstColors.SurfaceHighest,
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }

            // T3: Configurable Max Burst Limit
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(BurstColors.SurfaceLowest)
                    .border(1.dp, BurstColors.SubtleHairline, RoundedCornerShape(24.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Max Burst Alarms",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BurstColors.OnSurface
                )
                Text(
                    text = "Maximum alarms you can sweep in a single burst.",
                    fontSize = 12.5.sp,
                    color = BurstColors.OnSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(6, 10, 16, 24).forEach { cap ->
                        val selected = cap == maxBurstAlarms
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (selected) BurstColors.Primary else BurstColors.SurfaceLow)
                                .clickable { onSelectMaxBurstAlarms(cap) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$cap×",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else BurstColors.OnSurface
                            )
                        }
                    }
                }
            }

            // Appearance: System / Light / Dark Theme
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(BurstColors.SurfaceLowest)
                    .border(1.dp, BurstColors.SubtleHairline, RoundedCornerShape(24.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Appearance",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BurstColors.OnSurface
                )
                Text(
                    text = "Applies across the dial and ringing screen.",
                    fontSize = 12.5.sp,
                    color = BurstColors.OnSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        val selected = mode == themeMode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (selected) BurstColors.Primary else BurstColors.SurfaceLow)
                                .clickable { onSelectThemeMode(mode) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else BurstColors.OnSurface
                            )
                        }
                    }
                }
            }

            // Time Format: System / 12h / 24h
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(BurstColors.SurfaceLowest)
                    .border(1.dp, BurstColors.SubtleHairline, RoundedCornerShape(24.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Time Format",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BurstColors.OnSurface
                )
                Text(
                    text = "Consistent across the dial, alarm list, and ringing screen.",
                    fontSize = 12.5.sp,
                    color = BurstColors.OnSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimeFormatMode.entries.forEach { mode ->
                        val selected = mode == timeFormatMode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (selected) BurstColors.Primary else BurstColors.SurfaceLow)
                                .clickable { onSelectTimeFormatMode(mode) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else BurstColors.OnSurface
                            )
                        }
                    }
                }
            }

            // Alarm Sound picker
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(BurstColors.SurfaceLowest)
                    .border(1.dp, BurstColors.SubtleHairline, RoundedCornerShape(24.dp))
                    .clickable(onClick = onPickAlarmSound)
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Alarm Sound",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.OnSurface
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = alarmSoundTitle,
                        fontSize = 12.5.sp,
                        color = BurstColors.OnSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Choose alarm sound",
                    tint = BurstColors.Outline,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun BurstAppPreview() {
    BurstAlarmTheme {
        BurstApp()
    }
}
