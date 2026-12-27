package com.roiguri.burstalarm.ui

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.roiguri.burstalarm.alarm.AlarmPermissionHelper
import com.roiguri.burstalarm.alarm.AlarmVolumeHelper
import com.roiguri.burstalarm.alarm.AlarmVolumeStatus
import com.roiguri.burstalarm.model.AlarmCluster
import com.roiguri.burstalarm.model.DialGestureMode
import com.roiguri.burstalarm.model.DialState
import com.roiguri.burstalarm.model.TimeFormatMode
import com.roiguri.burstalarm.ui.alarms.ActiveBurstsCompanionPane
import com.roiguri.burstalarm.ui.alarms.AlarmsScreen
import com.roiguri.burstalarm.ui.alarms.BurstsSheet
import com.roiguri.burstalarm.ui.alarms.PolarDialMath
import com.roiguri.burstalarm.ui.alarms.PresetsSheet
import com.roiguri.burstalarm.ui.alarms.SettingsScreen
import com.roiguri.burstalarm.ui.designsystem.BurstModalBottomSheet
import com.roiguri.burstalarm.ui.designsystem.BurstTokens
import com.roiguri.burstalarm.ui.designsystem.rememberAntiBounceSheetNestedScroll
import com.roiguri.burstalarm.ui.navigation.BurstBottomNavigationBar
import com.roiguri.burstalarm.ui.navigation.BurstDestination
import com.roiguri.burstalarm.ui.navigation.BurstNavigationRail
import com.roiguri.burstalarm.ui.theme.AppThemeMode
import com.roiguri.burstalarm.ui.theme.BurstAlarmTheme
import com.roiguri.burstalarm.ui.theme.BurstColors
import com.roiguri.burstalarm.ui.theme.LocalIs24Hour
import com.roiguri.burstalarm.ui.timers.TimersMode
import com.roiguri.burstalarm.ui.timers.TimersScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.roundToInt

private val DialStateSaver = listSaver<DialState, Any>(
    save = { state ->
        listOf(
            state.startMin,
            state.durationMin,
            state.intervalMin,
            state.label,
            state.repeatDays.toList()
        )
    },
    restore = { raw ->
        @Suppress("UNCHECKED_CAST")
        val savedDays = (raw.getOrNull(4) as? List<Int>)?.toSet() ?: emptySet()
        DialState(
            startMin = raw[0] as Int,
            durationMin = raw[1] as Int,
            intervalMin = raw[2] as Int,
            label = raw[3] as String,
            repeatDays = savedDays,
            gesture = DialGestureMode.IDLE
        )
    }
)

private data class PendingOverlapConflict(
    val incomingMinutes: List<Int>,
    val intervalMin: Int,
    val overlappingClusters: List<AlarmCluster>,
    val collidingMinutes: Set<Int>,
    val editingClusterId: Long? = null,
    val label: String = "",
    val repeatDays: Set<Int> = emptySet()
)

@Composable
fun BurstApp(
    viewModel: BurstViewModel = viewModel(),
    requestedDestination: BurstDestination? = null,
    requestedTimersMode: String? = null,
    onConsumeRequestedDestination: () -> Unit = {}
) {
    val clusters by viewModel.clusters.collectAsStateWithLifecycle()
    val timers by viewModel.timers.collectAsStateWithLifecycle()
    val workoutRunState by viewModel.workoutRunState.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()

    val showImUpButton = prefs.showImUpButton
    val maxBurstAlarms = prefs.maxBurstAlarms
    val presetSlots = prefs.presetSlots

    var dialState by rememberSaveable(stateSaver = DialStateSaver) {
        mutableStateOf(prefs.toDialState())
    }
    var hasHydratedDial by rememberSaveable { mutableStateOf(false) }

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

    var currentDestination by rememberSaveable { mutableStateOf(BurstDestination.ALARMS) }
    var timersMode by rememberSaveable { mutableStateOf(TimersMode.TIMER) }
    var workoutDraft by remember { mutableStateOf(prefs.lastWorkoutConfig) }
    var hasHydratedWorkout by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(prefs.lastWorkoutConfig, prefs.hasSeededInitialData) {
        if (!hasHydratedWorkout) {
            workoutDraft = prefs.lastWorkoutConfig
            if (prefs.hasSeededInitialData) {
                hasHydratedWorkout = true
            }
        }
    }

    LaunchedEffect(requestedDestination, requestedTimersMode) {
        if (requestedDestination != null || !requestedTimersMode.isNullOrBlank()) {
            if (requestedDestination != null) {
                currentDestination = requestedDestination
            }
            if (requestedTimersMode == "WORKOUT") {
                timersMode = TimersMode.WORKOUT
            }
            onConsumeRequestedDestination()
        }
    }
    var armConfirmationText by remember { mutableStateOf<String?>(null) }
    var armFeedbackIsWarning by remember { mutableStateOf(false) }
    var showBurstsSheet by rememberSaveable { mutableStateOf(false) }
    var showPresetsSheet by rememberSaveable { mutableStateOf(false) }
    var presetsInitialSlot by rememberSaveable { mutableIntStateOf(0) }
    var pendingOverlap by remember { mutableStateOf<PendingOverlapConflict?>(null) }
    var editingClusterId by rememberSaveable { mutableStateOf<Long?>(null) }
    var presetPulseKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(currentDestination) {
        if (currentDestination != BurstDestination.ALARMS && editingClusterId != null) {
            editingClusterId = null
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var permissionStatus by remember { mutableStateOf(AlarmPermissionHelper.check(context)) }
    var alarmVolumeStatus by remember { mutableStateOf(AlarmVolumeHelper.check(context)) }
    var showLowVolumeSheet by rememberSaveable { mutableStateOf(false) }
    var hasRequestedNotifRuntime by rememberSaveable { mutableStateOf(false) }

    fun checkLowAlarmVolumeAfterArm() {
        val latest = AlarmVolumeHelper.check(context)
        alarmVolumeStatus = latest
        if (latest.isLow) {
            showLowVolumeSheet = true
        }
    }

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
                alarmVolumeStatus = AlarmVolumeHelper.check(context)
                val c = Calendar.getInstance()
                nowDayOfWeek = c.get(Calendar.DAY_OF_WEEK)
                nowMinuteOfDay = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(context) {
        val refreshVolume = {
            val latest = AlarmVolumeHelper.check(context)
            if (latest != alarmVolumeStatus) {
                alarmVolumeStatus = latest
            }
        }
        val volumeObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refreshVolume()
            }
        }
        val volumeReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                refreshVolume()
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                Settings.System.CONTENT_URI,
                true,
                volumeObserver
            )
        }
        runCatching {
            ContextCompat.registerReceiver(
                context,
                volumeReceiver,
                IntentFilter(AlarmVolumeHelper.ACTION_VOLUME_CHANGED),
                ContextCompat.RECEIVER_EXPORTED
            )
        }
        onDispose {
            runCatching { context.contentResolver.unregisterContentObserver(volumeObserver) }
            runCatching { context.unregisterReceiver(volumeReceiver) }
        }
    }

    val is24Hour = LocalIs24Hour.current
    val activeClusters = clusters.filter { !it.isArchived }
    val archivedClusters = clusters.filter { it.isArchived }
    val armedPresetKeys = remember(activeClusters) {
        activeClusters
            .filter { it.isEnabled && it.enabledCount > 0 }
            .map { "${it.startTimeMinutes}:${it.instances.size}:${it.intervalMinutes}" }
            .toSet()
    }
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

    val handleFixPermission: () -> Unit = {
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
            !permissionStatus.promotedNotificationsGranted -> {
                AlarmPermissionHelper.openPromotedNotificationSettings(context)
            }
        }
    }

    val handlePickAlarmSound: () -> Unit = {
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
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(BurstColors.Surface)
    ) {
        val outerWindowLayout = AdaptiveLayoutMath
            .resolveWindowLayout(maxWidth.value, maxHeight.value)
        val isWideHorizontal = outerWindowLayout.isWideHorizontal
        val isExpandedTwoPane = outerWindowLayout == BurstWindowLayout.EXPANDED_TWO_PANE

        LaunchedEffect(isExpandedTwoPane) {
            if (isExpandedTwoPane && showBurstsSheet) {
                showBurstsSheet = false
            }
        }

        Scaffold(
            containerColor = BurstColors.Surface,
            contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
            bottomBar = {
                if (!isWideHorizontal) {
                    val activeTimersBadge = timers.size + (if (workoutRunState != null && !workoutRunState!!.isComplete) 1 else 0)
                    BurstBottomNavigationBar(
                        currentDestination = currentDestination,
                        onSelect = { currentDestination = it },
                        activeTimersCount = activeTimersBadge
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideHorizontal) {
                    val activeTimersBadge = timers.size + (if (workoutRunState != null && !workoutRunState!!.isComplete) 1 else 0)
                    BurstNavigationRail(
                        currentDestination = currentDestination,
                        onSelect = { currentDestination = it },
                        activeTimersCount = activeTimersBadge
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    when (currentDestination) {
                        BurstDestination.ALARMS -> {
                            AlarmsScreen(
                                dialState = dialState,
                                maxBurstAlarms = maxBurstAlarms,
                                armConfirmationText = armConfirmationText,
                                armFeedbackIsWarning = armFeedbackIsWarning,
                                nowMinuteOfDay = nowMinuteOfDay,
                                activeCount = activeClusters.count { it.isEnabled && it.enabledCount > 0 },
                                nextAlarmSummary = nextSummary,
                                permissionStatus = permissionStatus,
                                alarmVolumeStatus = alarmVolumeStatus,
                                editingSummary = editingSummary,
                                onCancelEdit = { editingClusterId = null },
                                onAdjustAlarmVolume = {
                                    alarmVolumeStatus = AlarmVolumeHelper.check(context)
                                    showLowVolumeSheet = true
                                },
                                onFixPermission = handleFixPermission,
                                presetSlots = presetSlots,
                                armedPresetKeys = armedPresetKeys,
                                presetPulseKey = presetPulseKey,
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
                                                PolarDialMath.repeatDaysCanCollide(existing.repeatDays, dialState.repeatDays) &&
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
                                                editingClusterId = activeEdit.id,
                                                label = dialState.label,
                                                repeatDays = dialState.repeatDays
                                            )
                                        } else {
                                            viewModel.updateClusterSchedule(
                                                clusterId = activeEdit.id,
                                                startMin = alarmMins.first(),
                                                intervalMin = dialState.intervalMin,
                                                minutes = alarmMins,
                                                repeatDays = dialState.repeatDays,
                                                label = dialState.label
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
                                            existing.instances.size == alarmMins.size &&
                                            existing.repeatDays == dialState.repeatDays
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
                                            checkLowAlarmVolumeAfterArm()
                                        }
                                        else -> {
                                            // Check for overlap against any enabled active cluster (T6 + repeatDays aware)
                                            val overlapping = activeClusters.filter { existing ->
                                                existing.isEnabled &&
                                                    PolarDialMath.repeatDaysCanCollide(existing.repeatDays, dialState.repeatDays) &&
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
                                                    label = dialState.label,
                                                    repeatDays = dialState.repeatDays
                                                )
                                            } else {
                                                viewModel.armNewCluster(
                                                    startMin = alarmMins.first(),
                                                    intervalMin = dialState.intervalMin,
                                                    minutes = alarmMins,
                                                    label = dialState.label,
                                                    repeatDays = dialState.repeatDays
                                                )
                                                val label = if (alarmMins.size == 1) "Alarm Set" else "${alarmMins.size} Alarms Set"
                                                scope.launch {
                                                    armFeedbackIsWarning = false
                                                    armConfirmationText = label
                                                    delay(1500L)
                                                    if (armConfirmationText == label) armConfirmationText = null
                                                }
                                                checkLowAlarmVolumeAfterArm()
                                            }
                                        }
                                    }
                                },
                                onApplyPreset = { preset ->
                                    // Load preset onto dial (exit any edit mode) and pulse the Set CTA
                                    editingClusterId = null
                                    presetPulseKey += 1
                                    val clampedCount = preset.count.coerceAtMost(maxBurstAlarms)
                                    val newDur = (clampedCount - 1).coerceAtLeast(0) * preset.intervalMinutes
                                    dialState = dialState.copy(
                                        startMin = preset.startTimeMinutes,
                                        intervalMin = preset.intervalMinutes,
                                        durationMin = newDur,
                                        label = preset.label,
                                        repeatDays = emptySet()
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
                                onOpenBurstsSheet = {
                                    if (!isExpandedTwoPane) showBurstsSheet = true
                                },
                                companionPane = if (isExpandedTwoPane) {
                                    {
                                        ActiveBurstsCompanionPane(
                                            activeClusters = activeClusters,
                                            archivedClusters = archivedClusters,
                                            nowMinuteOfDay = nowMinuteOfDay,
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
                                            onUpdateClusterLabel = { clusterId, newLabel ->
                                                viewModel.updateClusterLabel(clusterId, newLabel)
                                            },
                                            onEditOnDial = { id ->
                                                val target = clusters.find { it.id == id } ?: return@ActiveBurstsCompanionPane
                                                val count = target.instances.size.coerceAtMost(maxBurstAlarms)
                                                val newDur = (count - 1).coerceAtLeast(0) * target.intervalMinutes
                                                editingClusterId = target.id
                                                dialState = dialState.copy(
                                                    startMin = target.firstMinute,
                                                    intervalMin = target.intervalMinutes,
                                                    durationMin = newDur,
                                                    label = target.label,
                                                    repeatDays = target.repeatDays
                                                )
                                            },
                                            onArchiveCluster = { id -> viewModel.archiveCluster(id) },
                                            onDeleteCluster = { id -> viewModel.deleteCluster(id) },
                                            onRearmCluster = { id -> viewModel.rearmArchivedCluster(id) }
                                        )
                                    }
                                } else {
                                    null
                                }
                            )
                        }

                        BurstDestination.TIMERS -> {
                            TimersScreen(
                                mode = timersMode,
                                onModeChange = { timersMode = it },
                                timers = timers,
                                presetSlots = prefs.timerPresetSlots,
                                recentLabels = prefs.recentTimerLabels,
                                onStartTimer = { sec, label -> viewModel.startNewTimer(sec, label) },
                                onStartPreset = { preset -> viewModel.startTimerPreset(preset) },
                                onUpdatePresetSlot = { idx, updated ->
                                    viewModel.updateTimerPresetSlot(idx, updated)
                                },
                                onPauseTimer = { viewModel.pauseTimer(it) },
                                onResumeTimer = { viewModel.resumeTimer(it) },
                                onAddOneMinute = { viewModel.addOneMinuteToTimer(it) },
                                onUpdateTimerLabel = { id, label -> viewModel.updateTimerLabel(id, label) },
                                onDeleteTimer = { viewModel.deleteTimer(it) },
                                workoutDraft = workoutDraft,
                                onWorkoutDraftChange = { updated ->
                                    workoutDraft = updated
                                    viewModel.saveLastWorkoutConfig(updated)
                                },
                                workoutTemplates = prefs.workoutTemplates,
                                recentWorkoutExercises = prefs.recentWorkoutExercises,
                                workoutSoundPack = prefs.workoutSoundPack,
                                speakWorkoutExercises = prefs.speakWorkoutExercises,
                                onSelectWorkoutSoundPack = { viewModel.setWorkoutSoundPack(it) },
                                onToggleSpeakWorkoutExercises = { viewModel.setSpeakWorkoutExercises(it) },
                                workoutRunState = workoutRunState,
                                onStartWorkout = { cfg -> viewModel.startWorkout(cfg) },
                                onPauseWorkout = { viewModel.pauseWorkout() },
                                onResumeWorkout = { viewModel.resumeWorkout() },
                                onSkipWorkoutPhase = { viewModel.skipWorkoutPhase() },
                                onRestartWorkoutSet = { viewModel.restartWorkoutSet() },
                                onStopWorkout = { viewModel.stopWorkout() },
                                onSaveWorkoutTemplate = { tpl ->
                                    viewModel.saveWorkoutTemplate(tpl)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Saved \"${tpl.name}\"")
                                    }
                                },
                                onDeleteWorkoutTemplate = { id -> viewModel.deleteWorkoutTemplate(id) }
                            )
                        }

                        BurstDestination.SETTINGS -> {
                            SettingsScreen(
                                showImUpButton = showImUpButton,
                                maxBurstAlarms = maxBurstAlarms,
                                themeMode = prefs.themeMode,
                                timeFormatMode = prefs.timeFormatMode,
                                alarmSoundTitle = prefs.alarmSoundTitle,
                                alarmVolumeStatus = alarmVolumeStatus,
                                permissionStatus = permissionStatus,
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
                                onPickAlarmSound = handlePickAlarmSound,
                                onSetAlarmVolume = { targetVol ->
                                    val updated = AlarmVolumeHelper.setAlarmVolume(
                                        context,
                                        targetVol,
                                        showSystemUi = false
                                    )
                                    alarmVolumeStatus = updated
                                    updated
                                },
                                onFixNotifications = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasRequestedNotifRuntime) {
                                        hasRequestedNotifRuntime = true
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        AlarmPermissionHelper.openNotificationSettings(context)
                                    }
                                },
                                onFixExactAlarms = {
                                    AlarmPermissionHelper.openExactAlarmSettings(context)
                                },
                                onFixFullScreenIntent = {
                                    AlarmPermissionHelper.openFullScreenIntentSettings(context)
                                },
                                onFixPromotedNotifications = {
                                    AlarmPermissionHelper.openPromotedNotificationSettings(context)
                                }
                            )
                        }
                    }

                    // Top-floating Snackbar positioned cleanly for portrait & compact landscape headers
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(
                                top = if (isWideHorizontal) 10.dp else 14.dp,
                                start = 16.dp,
                                end = 16.dp
                            )
                    )
                }
            }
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
            onUpdateClusterLabel = { clusterId, newLabel ->
                viewModel.updateClusterLabel(clusterId, newLabel)
            },
            onEditOnDial = { id ->
                val target = clusters.find { it.id == id } ?: return@BurstsSheet
                val count = target.instances.size.coerceAtMost(maxBurstAlarms)
                val newDur = (count - 1).coerceAtLeast(0) * target.intervalMinutes
                editingClusterId = target.id
                dialState = dialState.copy(
                    startMin = target.firstMinute,
                    intervalMin = target.intervalMinutes,
                    durationMin = newDur,
                    label = target.label,
                    repeatDays = target.repeatDays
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
                        deleteOtherIds = replaceIds,
                        repeatDays = overlapConflict.repeatDays,
                        label = overlapConflict.label
                    )
                    editingClusterId = null
                } else {
                    viewModel.replaceClustersWithNew(
                        replaceIds = replaceIds,
                        startMin = overlapConflict.incomingMinutes.first(),
                        intervalMin = overlapConflict.intervalMin,
                        minutes = overlapConflict.incomingMinutes,
                        label = overlapConflict.label,
                        repeatDays = overlapConflict.repeatDays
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
                if (editId == null) {
                    checkLowAlarmVolumeAfterArm()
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
                        enabledFlags = enabledFlags,
                        repeatDays = overlapConflict.repeatDays,
                        label = overlapConflict.label
                    )
                    editingClusterId = null
                } else {
                    viewModel.armNewCluster(
                        startMin = overlapConflict.incomingMinutes.first(),
                        intervalMin = overlapConflict.intervalMin,
                        minutes = overlapConflict.incomingMinutes,
                        enabledFlags = enabledFlags,
                        label = overlapConflict.label,
                        repeatDays = overlapConflict.repeatDays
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
                if (editId == null) {
                    checkLowAlarmVolumeAfterArm()
                }
            },
            onDismiss = { pendingOverlap = null }
        )
    }

    if (showLowVolumeSheet) {
        LowAlarmVolumeSheet(
            volumeStatus = alarmVolumeStatus,
            onSetVolume = { newVol ->
                val updated = AlarmVolumeHelper.setAlarmVolume(
                    context = context,
                    volume = newVol,
                    showSystemUi = false
                )
                alarmVolumeStatus = updated
                updated
            },
            onOpenSystemVolume = {
                AlarmVolumeHelper.showSystemAlarmVolumeSlider(context)
            },
            onRaiseToRecommended = {
                alarmVolumeStatus = AlarmVolumeHelper.raiseToRecommended(context)
                showLowVolumeSheet = false
            },
            onDismiss = { showLowVolumeSheet = false }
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
    val is24Hour = LocalIs24Hour.current
    val useLandscapeModal = rememberUseLandscapeModalLayout()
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
    val keepLabel = if (conflict.collidingMinutes.isNotEmpty()) {
        "Keep both · skip ${conflict.collidingMinutes.size} colliding"
    } else {
        "Keep both"
    }

    if (useLandscapeModal) {
        AdaptiveWideModalDialog(
            onDismissRequest = onDismiss,
            maxDialogWidth = 620.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1.15f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Overlapping Burst",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.OnSurface
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(BurstColors.SurfaceLowest)
                            .border(1.dp, BurstColors.SubtleHairline, RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "New: $incomingRange (${conflict.incomingMinutes.size}×${conflict.intervalMin}m)",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BurstColors.OnSurface
                        )
                        Text(
                            text = "Overlaps active: $existingSummary",
                            fontSize = 12.sp,
                            color = BurstColors.OnSurfaceVariant
                        )
                        if (conflict.collidingMinutes.isNotEmpty()) {
                            val collided = conflict.collidingMinutes.sorted().joinToString(", ") {
                                PolarDialMath.formatTime(it, is24Hour)
                            }
                            Text(
                                text = "Exact collisions: $collided",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = BurstColors.Primary
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onReplaceExisting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BurstColors.Primary,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = "Replace existing",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Button(
                        onClick = onKeepBothSkipCollisions,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BurstColors.SurfaceContainer,
                            contentColor = BurstColors.OnSurface
                        )
                    ) {
                        Text(
                            text = keepLabel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss)
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = BurstColors.OnSurfaceVariant
                        )
                    }
                }
            }
        }
        return
    }

    val antiBounceNestedScroll = rememberAntiBounceSheetNestedScroll()
    BurstModalBottomSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nestedScroll(antiBounceNestedScroll)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = BurstTokens.SheetPaddingHorizontal)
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
private fun LowAlarmVolumeSheet(
    volumeStatus: AlarmVolumeStatus,
    onSetVolume: (Int) -> AlarmVolumeStatus,
    onOpenSystemVolume: () -> Unit,
    onRaiseToRecommended: () -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val useLandscapeModal = rememberUseLandscapeModalLayout()
    val isMuted = volumeStatus.isMuted
    val isLow = volumeStatus.isLow

    val iconVector = when {
        isMuted -> Icons.AutoMirrored.Rounded.VolumeOff
        isLow -> Icons.AutoMirrored.Rounded.VolumeDown
        else -> Icons.AutoMirrored.Rounded.VolumeUp
    }
    val iconContainerColor by animateColorAsState(
        targetValue = when {
            isMuted -> BurstColors.PrimaryFixed
            isLow -> BurstColors.SecondaryFixed
            else -> BurstColors.EmeraldTint
        },
        animationSpec = tween(180),
        label = "volIconBg"
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            isMuted -> BurstColors.Primary
            isLow -> BurstColors.Secondary
            else -> BurstColors.EmeraldIcon
        },
        animationSpec = tween(180),
        label = "volIconTint"
    )
    val sliderAccent by animateColorAsState(
        targetValue = if (isLow) BurstColors.Primary else BurstColors.EmeraldIcon,
        animationSpec = tween(180),
        label = "volSliderAccent"
    )
    val keepLowAlpha by animateFloatAsState(
        targetValue = if (isLow) 1f else 0f,
        animationSpec = tween(160),
        label = "keepLowAlpha"
    )
    val titleText = when {
        isMuted -> "Alarm Volume is Muted"
        isLow -> "Alarm Volume is Low"
        else -> "Alarm Volume Ready"
    }
    val recommendedPercent = AlarmVolumeHelper.evaluate(
        currentVolume = AlarmVolumeHelper.recommendedVolume(volumeStatus.maxVolume),
        maxVolume = volumeStatus.maxVolume,
        minVolume = volumeStatus.minVolume
    ).percent

    val systemFloat = if (isMuted) {
        volumeStatus.minVolume.toFloat()
    } else {
        volumeStatus.currentVolume.toFloat()
    }
    var isDragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(systemFloat) }
    var hitOsFloor by remember { mutableStateOf(false) }

    LaunchedEffect(systemFloat, isDragging) {
        if (!isDragging) {
            if (dragValue != systemFloat) {
                hitOsFloor = false
            }
            dragValue = systemFloat
        }
    }
    val settledSliderValue by animateFloatAsState(
        targetValue = dragValue,
        animationSpec = tween(durationMillis = 120),
        label = "volSliderSettled"
    )
    val floorHintAlpha by animateFloatAsState(
        targetValue = if (hitOsFloor) 1f else 0f,
        animationSpec = tween(160),
        label = "volFloorHintAlpha"
    )

    @Composable
    fun SmoothAlarmSlider() {
        if (volumeStatus.maxVolume > volumeStatus.minVolume) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Slider(
                    value = if (isDragging) dragValue else settledSliderValue,
                    onValueChange = { raw ->
                        isDragging = true
                        dragValue = raw
                        val target = raw.roundToInt().coerceIn(volumeStatus.minVolume, volumeStatus.maxVolume)
                        if (target != volumeStatus.currentVolume || (isMuted && target > 0)) {
                            val result = onSetVolume(target)
                            if (target < result.currentVolume) {
                                hitOsFloor = true
                            } else {
                                if (target > volumeStatus.currentVolume) hitOsFloor = false
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                        }
                    },
                    onValueChangeFinished = {
                        isDragging = false
                        dragValue = if (isMuted) {
                            volumeStatus.minVolume.toFloat()
                        } else {
                            volumeStatus.currentVolume.toFloat()
                        }
                    },
                    valueRange = volumeStatus.minVolume.toFloat()..volumeStatus.maxVolume.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = sliderAccent,
                        activeTrackColor = sliderAccent,
                        inactiveTrackColor = BurstColors.SurfaceHighest
                    )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .alpha(floorHintAlpha),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Use volume buttons to go lower · ",
                        fontSize = 11.sp,
                        color = BurstColors.Outline,
                        maxLines = 1
                    )
                    Text(
                        text = "System",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.Primary,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(enabled = hitOsFloor, role = Role.Button, onClick = onOpenSystemVolume)
                            .padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }

    if (useLandscapeModal) {
        AdaptiveWideModalDialog(
            onDismissRequest = onDismiss,
            maxDialogWidth = 620.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1.35f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(iconContainerColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = iconVector,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Text(
                            text = titleText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BurstColors.OnSurface
                        )
                    }

                    val cardShape = RoundedCornerShape(BurstTokens.InnerCardCornerCompact)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(BurstColors.SurfaceLowest)
                            .border(1.dp, BurstColors.SubtleHairline, cardShape)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = volumeStatus.explanation,
                            fontSize = 12.sp,
                            lineHeight = 16.5.sp,
                            minLines = 2,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = BurstColors.OnSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Alarm Volume",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BurstColors.OnSurface
                            )
                            Text(
                                text = if (isMuted) "Muted (0%)" else "${volumeStatus.percent}%",
                                style = TextStyle(
                                    fontFamily = FontFamily.SansSerif,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = iconTint
                            )
                        }
                        SmoothAlarmSlider()
                    }
                }

                Column(
                    modifier = Modifier.weight(0.9f),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Button(
                        onClick = if (isLow) onRaiseToRecommended else onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BurstColors.Primary,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = if (isLow) "Turn Up to $recommendedPercent%" else "Done",
                            fontSize = if (isLow) 13.5.sp else 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(keepLowAlpha)
                            .clip(CircleShape)
                            .background(BurstColors.SurfaceLow)
                            .border(1.dp, BurstColors.SubtleHairline, CircleShape)
                            .clickable(enabled = isLow, role = Role.Button, onClick = onDismiss)
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Keep Low Volume",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BurstColors.OnSurfaceVariant
                        )
                    }
                }
            }
        }
        return
    }

    val antiBounceNestedScroll = rememberAntiBounceSheetNestedScroll()
    BurstModalBottomSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nestedScroll(antiBounceNestedScroll)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = BurstTokens.SheetPaddingHorizontal)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(iconContainerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Text(
                    text = titleText,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BurstColors.OnSurface
                )
            }

            val cardShape = RoundedCornerShape(BurstTokens.InnerCardCorner)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(BurstColors.SurfaceLowest)
                    .border(1.dp, BurstColors.SubtleHairline, cardShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = volumeStatus.explanation,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = BurstColors.OnSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Alarm Volume",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.OnSurface
                    )
                    Text(
                        text = if (isMuted) "Muted (0%)" else "${volumeStatus.percent}%",
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = iconTint
                    )
                }

                SmoothAlarmSlider()
            }

            Button(
                onClick = if (isLow) onRaiseToRecommended else onDismiss,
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
                    text = if (isLow) "Turn Up to $recommendedPercent%" else "Done",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(keepLowAlpha)
                    .clip(CircleShape)
                    .clickable(enabled = isLow, role = Role.Button, onClick = onDismiss)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Keep Low Volume",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = BurstColors.OnSurfaceVariant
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
