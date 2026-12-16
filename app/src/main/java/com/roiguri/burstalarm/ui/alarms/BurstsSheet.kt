package com.roiguri.burstalarm.ui.alarms

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.model.AlarmCluster
import com.roiguri.burstalarm.ui.AdaptiveEndSideSheet
import com.roiguri.burstalarm.ui.AdaptiveWideModalDialog
import com.roiguri.burstalarm.ui.designsystem.BurstConfirmDialog
import com.roiguri.burstalarm.ui.designsystem.BurstDonePill
import com.roiguri.burstalarm.ui.designsystem.BurstModalBottomSheet
import com.roiguri.burstalarm.ui.designsystem.BurstSwitch
import com.roiguri.burstalarm.ui.designsystem.BurstTokens
import com.roiguri.burstalarm.ui.designsystem.rememberAntiBounceSheetNestedScroll
import com.roiguri.burstalarm.ui.rememberUseLandscapeModalLayout
import com.roiguri.burstalarm.ui.theme.BurstColors
import com.roiguri.burstalarm.ui.theme.LocalIs24Hour
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private val LongSetSaver = listSaver<Set<Long>, Long>(
    save = { it.toList() },
    restore = { it.toSet() }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BurstsSheet(
    activeClusters: List<AlarmCluster>,
    archivedClusters: List<AlarmCluster>,
    nowMinuteOfDay: Int,
    onDismiss: () -> Unit,
    onToggleCluster: (Long) -> Unit,
    onToggleInstance: (Long, Long) -> Unit,
    onToggleRepeatDay: (Long, Int) -> Unit,
    onToggleCascade: (Long) -> Unit,
    onUpdateClusterTime: (Long, Int) -> Unit,
    onUpdateClusterLabel: (Long, String) -> Unit = { _, _ -> },
    onEditOnDial: (Long) -> Unit,
    onArchiveCluster: (Long) -> Unit,
    onDeleteCluster: (Long) -> Unit,
    onRearmCluster: (Long) -> Unit
) {
    val useLandscapeModal = rememberUseLandscapeModalLayout()

    if (useLandscapeModal) {
        AdaptiveEndSideSheet(onDismissRequest = onDismiss) {
            BurstsPaneBody(
                activeClusters = activeClusters,
                archivedClusters = archivedClusters,
                nowMinuteOfDay = nowMinuteOfDay,
                compact = true,
                showDoneButton = true,
                onDismiss = onDismiss,
                onToggleCluster = onToggleCluster,
                onToggleInstance = onToggleInstance,
                onToggleRepeatDay = onToggleRepeatDay,
                onToggleCascade = onToggleCascade,
                onUpdateClusterTime = onUpdateClusterTime,
                onUpdateClusterLabel = onUpdateClusterLabel,
                onEditOnDial = onEditOnDial,
                onArchiveCluster = onArchiveCluster,
                onDeleteCluster = onDeleteCluster,
                onRearmCluster = onRearmCluster,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            )
        }
    } else {
        val antiBounceNestedScroll = rememberAntiBounceSheetNestedScroll()
        BurstModalBottomSheet(
            onDismissRequest = onDismiss
        ) {
            BurstsPaneBody(
                activeClusters = activeClusters,
                archivedClusters = archivedClusters,
                nowMinuteOfDay = nowMinuteOfDay,
                compact = false,
                showDoneButton = true,
                onDismiss = onDismiss,
                onToggleCluster = onToggleCluster,
                onToggleInstance = onToggleInstance,
                onToggleRepeatDay = onToggleRepeatDay,
                onToggleCascade = onToggleCascade,
                onUpdateClusterTime = onUpdateClusterTime,
                onUpdateClusterLabel = onUpdateClusterLabel,
                onEditOnDial = onEditOnDial,
                onArchiveCluster = onArchiveCluster,
                onDeleteCluster = onDeleteCluster,
                onRearmCluster = onRearmCluster,
                listModifier = Modifier.nestedScroll(antiBounceNestedScroll),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = BurstTokens.SheetPaddingHorizontal)
            )
        }
    }
}

/**
 * Persistent inline right-hand Active Bursts panel for wide tablet landscape windows.
 */
@Composable
fun ActiveBurstsCompanionPane(
    activeClusters: List<AlarmCluster>,
    archivedClusters: List<AlarmCluster>,
    nowMinuteOfDay: Int,
    onToggleCluster: (Long) -> Unit,
    onToggleInstance: (Long, Long) -> Unit,
    onToggleRepeatDay: (Long, Int) -> Unit,
    onToggleCascade: (Long) -> Unit,
    onUpdateClusterTime: (Long, Int) -> Unit,
    onUpdateClusterLabel: (Long, String) -> Unit = { _, _ -> },
    onEditOnDial: (Long) -> Unit,
    onArchiveCluster: (Long) -> Unit,
    onDeleteCluster: (Long) -> Unit,
    onRearmCluster: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val paneShape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(paneShape)
            .background(BurstColors.SurfaceLow)
            .border(1.dp, BurstColors.SubtleHairline, paneShape)
            .padding(18.dp)
    ) {
        BurstsPaneBody(
            activeClusters = activeClusters,
            archivedClusters = archivedClusters,
            nowMinuteOfDay = nowMinuteOfDay,
            compact = true,
            showDoneButton = false,
            onDismiss = {},
            onToggleCluster = onToggleCluster,
            onToggleInstance = onToggleInstance,
            onToggleRepeatDay = onToggleRepeatDay,
            onToggleCascade = onToggleCascade,
            onUpdateClusterTime = onUpdateClusterTime,
            onUpdateClusterLabel = onUpdateClusterLabel,
            onEditOnDial = onEditOnDial,
            onArchiveCluster = onArchiveCluster,
            onDeleteCluster = onDeleteCluster,
            onRearmCluster = onRearmCluster,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun BurstsPaneBody(
    activeClusters: List<AlarmCluster>,
    archivedClusters: List<AlarmCluster>,
    nowMinuteOfDay: Int,
    compact: Boolean,
    showDoneButton: Boolean,
    onDismiss: () -> Unit,
    onToggleCluster: (Long) -> Unit,
    onToggleInstance: (Long, Long) -> Unit,
    onToggleRepeatDay: (Long, Int) -> Unit,
    onToggleCascade: (Long) -> Unit,
    onUpdateClusterTime: (Long, Int) -> Unit,
    onUpdateClusterLabel: (Long, String) -> Unit,
    onEditOnDial: (Long) -> Unit,
    onArchiveCluster: (Long) -> Unit,
    onDeleteCluster: (Long) -> Unit,
    onRearmCluster: (Long) -> Unit,
    listModifier: Modifier = Modifier,
    modifier: Modifier = Modifier
) {
    // Start all active bursts collapsed by default; preserve UI state across rotation
    var expandedIds by rememberSaveable(stateSaver = LongSetSaver) { mutableStateOf(emptySet()) }
    var editingTimeClusterId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingLabelClusterId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingDeleteClusterId by rememberSaveable { mutableStateOf<Long?>(null) }
    var historyOpen by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier) {
        // Minimal Pixel Sheet Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = if (compact) 10.dp else 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = if (showDoneButton) 12.dp else 0.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Alarms",
                        fontSize = if (compact) 19.sp else 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.4).sp,
                        color = BurstColors.OnSurface
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(BurstColors.PrimaryFixed)
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${activeClusters.count { it.isEnabled && it.enabledCount > 0 }} armed",
                            style = TextStyle(
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Medium,
                                fontSize = if (compact) 11.sp else 11.5.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            softWrap = false,
                            color = BurstColors.OnPrimaryFixedVariant
                        )
                    }
                }
                if (!compact || !showDoneButton) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Scheduled alarms & bursts",
                        fontSize = 12.sp,
                        color = BurstColors.OnSurfaceVariant
                    )
                }
            }

            if (showDoneButton) {
                BurstDonePill(
                    onClick = onDismiss,
                    compact = compact
                )
            }
        }

        HorizontalDivider(color = BurstColors.SubtleHairline)
        Spacer(modifier = Modifier.height(if (compact) 10.dp else 14.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp),
            contentPadding = PaddingValues(bottom = if (compact) 12.dp else 32.dp),
            modifier = listModifier
                .fillMaxWidth()
                .then(if (compact) Modifier.weight(1f) else Modifier)
        ) {
            if (activeClusters.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(BurstColors.SurfaceLowest)
                            .border(1.dp, BurstColors.SubtleHairline, RoundedCornerShape(24.dp))
                            .padding(vertical = if (compact) 24.dp else 32.dp, horizontal = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No scheduled alarms. Sweep the dial to set one.",
                            fontSize = 13.5.sp,
                            color = BurstColors.OnSurfaceVariant
                        )
                    }
                }
            } else {
                items(activeClusters, key = { it.id }) { cluster ->
                    val isExpanded = cluster.id in expandedIds
                    ActiveClusterCard(
                        cluster = cluster,
                        nowMinuteOfDay = nowMinuteOfDay,
                        isExpanded = isExpanded,
                        onToggleExpand = {
                            expandedIds = if (isExpanded) expandedIds - cluster.id else expandedIds + cluster.id
                        },
                        onToggleCluster = { onToggleCluster(cluster.id) },
                        onToggleInstance = { instId -> onToggleInstance(cluster.id, instId) },
                        onToggleRepeatDay = { day -> onToggleRepeatDay(cluster.id, day) },
                        onToggleCascade = { onToggleCascade(cluster.id) },
                        onTapTime = { editingTimeClusterId = cluster.id },
                        onTapLabel = { editingLabelClusterId = cluster.id },
                        onEditOnDial = { onEditOnDial(cluster.id) },
                        onDelete = { pendingDeleteClusterId = cluster.id }
                    )
                }
            }

            // Collapsible Recent Section
            item {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { historyOpen = !historyOpen }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RECENT (${archivedClusters.size})",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp,
                        color = BurstColors.Outline
                    )
                    Icon(
                        imageVector = if (historyOpen) Icons.Rounded.KeyboardArrowDown else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = BurstColors.Outline,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (historyOpen) {
                items(archivedClusters, key = { "arch_${it.id}" }) { cluster ->
                    ArchivedClusterRow(
                        cluster = cluster,
                        onRearm = { onRearmCluster(cluster.id) },
                        onDelete = { pendingDeleteClusterId = cluster.id }
                    )
                }
            }
        }
    }

    val targetCluster = editingTimeClusterId?.let { id -> activeClusters.find { it.id == id } }
    if (targetCluster != null) {
        DirectTimeEditDialog(
            initialMinuteOfDay = targetCluster.firstMinute,
            title = if (targetCluster.isBurst) "Edit Burst Start Time" else "Edit Alarm Time",
            onConfirm = { newStartMin ->
                onUpdateClusterTime(targetCluster.id, newStartMin)
                editingTimeClusterId = null
            },
            onDismiss = { editingTimeClusterId = null }
        )
    }

    val labelTargetCluster = editingLabelClusterId?.let { id -> activeClusters.find { it.id == id } }
    if (labelTargetCluster != null) {
        AlarmLabelDialog(
            initialLabel = labelTargetCluster.label,
            onConfirm = { newLabel ->
                onUpdateClusterLabel(labelTargetCluster.id, newLabel)
                editingLabelClusterId = null
            },
            onDismiss = { editingLabelClusterId = null }
        )
    }

    val deleteTarget = pendingDeleteClusterId?.let { id ->
        activeClusters.find { it.id == id } ?: archivedClusters.find { it.id == id }
    }
    if (deleteTarget != null) {
        val is24Hour = LocalIs24Hour.current
        val rangeLabel = if (deleteTarget.isBurst) {
            "${PolarDialMath.formatTime(deleteTarget.firstMinute, is24Hour)} → ${PolarDialMath.formatTime(deleteTarget.lastMinute, is24Hour)}"
        } else {
            PolarDialMath.formatTime(deleteTarget.firstMinute, is24Hour)
        }
        BurstConfirmDialog(
            title = if (deleteTarget.isBurst) "Delete burst?" else "Delete alarm?",
            message = "Permanently remove $rangeLabel? This cannot be undone.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                onDeleteCluster(deleteTarget.id)
                pendingDeleteClusterId = null
            },
            onDismiss = { pendingDeleteClusterId = null }
        )
    }
}

@Composable
fun DirectTimeEditDialog(
    initialMinuteOfDay: Int,
    title: String,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val is24Hour = LocalIs24Hour.current
    val view = LocalView.current
    val norm = PolarDialMath.mod1440(initialMinuteOfDay)
    val initialHour24 = norm / 60
    val initialIsPm = initialHour24 >= 12
    val initialHourVal = if (is24Hour) {
        initialHour24
    } else {
        if (initialHour24 % 12 == 0) 12 else initialHour24 % 12
    }
    val initialMinVal = norm % 60

    val hourOptions = remember(is24Hour) { if (is24Hour) (0..23).toList() else (1..12).toList() }
    val minuteOptions = remember { (0..59).toList() }

    var isPm by rememberSaveable(initialMinuteOfDay) { mutableStateOf(initialIsPm) }
    var selectedHour by rememberSaveable(initialMinuteOfDay, is24Hour) { mutableIntStateOf(initialHourVal) }
    var selectedMin by rememberSaveable(initialMinuteOfDay) { mutableIntStateOf(initialMinVal) }

    // Scroll wheel by default (no auto-keyboard / no layout shift); extra tap on number enters typing mode
    var isTypingMode by rememberSaveable { mutableStateOf(false) }
    var focusTargetField by rememberSaveable { mutableIntStateOf(0) } // 0 = hour, 1 = minute

    var hourField by remember(initialMinuteOfDay, is24Hour) {
        val hStr = "%02d".format(initialHourVal)
        mutableStateOf(TextFieldValue(hStr, selection = TextRange(0, hStr.length)))
    }
    var minField by remember(initialMinuteOfDay) {
        val mStr = "%02d".format(initialMinVal)
        mutableStateOf(TextFieldValue(mStr, selection = TextRange(0, mStr.length)))
    }

    val hourFocus = remember { FocusRequester() }
    val minFocus = remember { FocusRequester() }

    LaunchedEffect(isTypingMode, focusTargetField) {
        if (isTypingMode) {
            val hStr = "%02d".format(selectedHour)
            val mStr = "%02d".format(selectedMin)
            hourField = TextFieldValue(hStr, selection = TextRange(0, hStr.length))
            minField = TextFieldValue(mStr, selection = TextRange(0, mStr.length))
            if (focusTargetField == 1) minFocus.requestFocus() else hourFocus.requestFocus()
        }
    }

    val parsedH = hourField.text.toIntOrNull()
    val parsedM = minField.text.toIntOrNull()
    val hourValid = if (is24Hour) parsedH != null && parsedH in 0..23 else parsedH != null && parsedH in 1..12
    val minValid = parsedM != null && parsedM in 0..59
    val isValid = if (isTypingMode) (hourValid && minValid) else true

    fun toMinuteOfDay(h: Int, m: Int, pm: Boolean): Int {
        val h24 = if (is24Hour) {
            h
        } else {
            when {
                h == 12 && !pm -> 0
                h == 12 && pm -> 12
                pm -> h + 12
                else -> h
            }
        }
        return h24 * 60 + m
    }

    fun resolvedMinuteOfDay(): Int {
        return if (isTypingMode) {
            toMinuteOfDay(parsedH!!, parsedM!!, isPm)
        } else {
            toMinuteOfDay(selectedHour, selectedMin, isPm)
        }
    }

    fun applySmartDigits(previous: String, incoming: TextFieldValue): TextFieldValue {
        val digitsOnly = incoming.text.filter { it.isDigit() }
        val resolved = when {
            digitsOnly.length <= 2 -> digitsOnly
            previous.length == 2 && digitsOnly.length == 3 -> {
                val inserted = findInsertedDigit(previous, digitsOnly)
                inserted.toString()
            }
            else -> digitsOnly.takeLast(2)
        }
        return TextFieldValue(text = resolved, selection = TextRange(resolved.length))
    }

    val useLandscapeModal = rememberUseLandscapeModalLayout()

    fun nudgeBy(delta: Int) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        val base = if (isValid) resolvedMinuteOfDay() else norm
        val shifted = PolarDialMath.mod1440(base + delta)
        val sh24 = shifted / 60
        isPm = sh24 >= 12
        val nextH = if (is24Hour) sh24 else if (sh24 % 12 == 0) 12 else sh24 % 12
        val nextM = shifted % 60
        selectedHour = nextH
        selectedMin = nextM
        val nh = "%02d".format(nextH)
        val nm = "%02d".format(nextM)
        hourField = TextFieldValue(nh, selection = TextRange(nh.length))
        minField = TextFieldValue(nm, selection = TextRange(nm.length))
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.OnSurface
                    )
                    if (isTypingMode) {
                        Text(
                            text = "Back to scroll wheel",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = BurstColors.Primary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { isTypingMode = false }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    } else {
                        Text(
                            text = "Scroll · Tap number to type",
                            fontSize = 11.sp,
                            color = BurstColors.Outline
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: compact scroll wheels (36dp row height) or typing inputs
                    if (!isTypingMode) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                WheelNumberPicker(
                                    items = hourOptions,
                                    selectedValue = selectedHour,
                                    itemHeight = 36.dp,
                                    onValueChange = { selectedHour = it },
                                    onTapSelected = {
                                        focusTargetField = 0
                                        isTypingMode = true
                                    }
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(text = "Hour", fontSize = 10.5.sp, color = BurstColors.Outline)
                            }
                            Text(
                                text = ":",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = BurstColors.OnSurfaceVariant,
                                modifier = Modifier.padding(bottom = 16.dp)
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                WheelNumberPicker(
                                    items = minuteOptions,
                                    selectedValue = selectedMin,
                                    itemHeight = 36.dp,
                                    onValueChange = { selectedMin = it },
                                    onTapSelected = {
                                        focusTargetField = 1
                                        isTypingMode = true
                                    }
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(text = "Minute", fontSize = 10.5.sp, color = BurstColors.Outline)
                            }
                            if (!is24Hour) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(bottom = 16.dp)
                                ) {
                                    listOf(false to "AM", true to "PM").forEach { (pmFlag, label) ->
                                        val selected = isPm == pmFlag
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (selected) BurstColors.Primary else BurstColors.SurfaceLow)
                                                .clickable {
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                    isPm = pmFlag
                                                }
                                                .padding(horizontal = 10.dp, vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (selected) Color.White else BurstColors.OnSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                TimeDigitBox(
                                    value = hourField,
                                    onValueChange = { incoming ->
                                        val prev = hourField.text
                                        val updated = applySmartDigits(prev, incoming)
                                        hourField = updated
                                        val h = updated.text.toIntOrNull()
                                        val maxH = if (is24Hour) 23 else 12
                                        val minH = if (is24Hour) 0 else 1
                                        if (h != null && h in minH..maxH) {
                                            selectedHour = h
                                            if (updated.text.length == 2 && prev.length < 2) {
                                                minFocus.requestFocus()
                                            }
                                        }
                                    },
                                    onFocusedSelectAll = {
                                        hourField = hourField.copy(selection = TextRange(0, hourField.text.length))
                                    },
                                    isError = hourField.text.isNotEmpty() && !hourValid,
                                    imeAction = ImeAction.Next,
                                    onImeAction = { minFocus.requestFocus() },
                                    focusRequester = hourFocus
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "Hour",
                                    fontSize = 10.5.sp,
                                    color = if (hourField.text.isNotEmpty() && !hourValid) BurstColors.Error else BurstColors.Outline
                                )
                            }
                            Text(
                                text = ":",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = BurstColors.OnSurfaceVariant,
                                modifier = Modifier.padding(bottom = 16.dp)
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                TimeDigitBox(
                                    value = minField,
                                    onValueChange = { incoming ->
                                        val updated = applySmartDigits(minField.text, incoming)
                                        minField = updated
                                        val m = updated.text.toIntOrNull()
                                        if (m != null && m in 0..59) {
                                            selectedMin = m
                                        }
                                    },
                                    onFocusedSelectAll = {
                                        minField = minField.copy(selection = TextRange(0, minField.text.length))
                                    },
                                    isError = minField.text.isNotEmpty() && !minValid,
                                    imeAction = ImeAction.Done,
                                    onImeAction = {
                                        if (isValid) onConfirm(resolvedMinuteOfDay())
                                    },
                                    focusRequester = minFocus
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "Minute",
                                    fontSize = 10.5.sp,
                                    color = if (minField.text.isNotEmpty() && !minValid) BurstColors.Error else BurstColors.Outline
                                )
                            }
                            if (!is24Hour) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(bottom = 16.dp)
                                ) {
                                    listOf(false to "AM", true to "PM").forEach { (pmFlag, label) ->
                                        val selected = isPm == pmFlag
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (selected) BurstColors.Primary else BurstColors.SurfaceLow)
                                                .selectable(
                                                    selected = selected,
                                                    role = Role.RadioButton,
                                                    onClick = {
                                                        if (!selected) {
                                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                            isPm = pmFlag
                                                        }
                                                    }
                                                )
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (selected) Color.White else BurstColors.OnSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Right: 2x2 quick nudges + Cancel / Save actions
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(listOf(-15, 15), listOf(-5, 5)).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    pair.forEach { delta ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(CircleShape)
                                                .background(BurstColors.SurfaceLow)
                                                .clickable { nudgeBy(delta) }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (delta > 0) "+${delta}m" else "${delta}m",
                                                style = TextStyle(
                                                    fontFamily = FontFamily.SansSerif,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 12.sp,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = BurstColors.OnSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = onDismiss) {
                                Text("Cancel", color = BurstColors.OnSurfaceVariant)
                            }
                            Button(
                                onClick = { if (isValid) onConfirm(resolvedMinuteOfDay()) },
                                enabled = isValid,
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
            }
        }
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BurstColors.Surface,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = BurstColors.OnSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isTypingMode) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            WheelNumberPicker(
                                items = hourOptions,
                                selectedValue = selectedHour,
                                onValueChange = { selectedHour = it },
                                onTapSelected = {
                                    focusTargetField = 0
                                    isTypingMode = true
                                }
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Hour",
                                fontSize = 11.sp,
                                color = BurstColors.Outline
                            )
                        }

                        Text(
                            text = ":",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = BurstColors.OnSurfaceVariant,
                            modifier = Modifier.padding(bottom = 18.dp)
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            WheelNumberPicker(
                                items = minuteOptions,
                                selectedValue = selectedMin,
                                onValueChange = { selectedMin = it },
                                onTapSelected = {
                                    focusTargetField = 1
                                    isTypingMode = true
                                }
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Minute",
                                fontSize = 11.sp,
                                color = BurstColors.Outline
                            )
                        }

                        if (!is24Hour) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(bottom = 18.dp)
                            ) {
                                listOf(false to "AM", true to "PM").forEach { (pmFlag, label) ->
                                    val selected = isPm == pmFlag
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) BurstColors.Primary else BurstColors.SurfaceLow)
                                            .clickable {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                isPm = pmFlag
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) Color.White else BurstColors.OnSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "Scroll to adjust · Tap number to type",
                        fontSize = 11.sp,
                        color = BurstColors.Outline
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            TimeDigitBox(
                                value = hourField,
                                onValueChange = { incoming ->
                                    val prev = hourField.text
                                    val updated = applySmartDigits(prev, incoming)
                                    hourField = updated
                                    val h = updated.text.toIntOrNull()
                                    val maxH = if (is24Hour) 23 else 12
                                    val minH = if (is24Hour) 0 else 1
                                    if (h != null && h in minH..maxH) {
                                        selectedHour = h
                                        if (updated.text.length == 2 && prev.length < 2) {
                                            minFocus.requestFocus()
                                        }
                                    }
                                },
                                onFocusedSelectAll = {
                                    hourField = hourField.copy(selection = TextRange(0, hourField.text.length))
                                },
                                isError = hourField.text.isNotEmpty() && !hourValid,
                                imeAction = ImeAction.Next,
                                onImeAction = { minFocus.requestFocus() },
                                focusRequester = hourFocus
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Hour",
                                fontSize = 11.sp,
                                color = if (hourField.text.isNotEmpty() && !hourValid) BurstColors.Error else BurstColors.Outline
                            )
                        }

                        Text(
                            text = ":",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = BurstColors.OnSurfaceVariant,
                            modifier = Modifier.padding(bottom = 18.dp)
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            TimeDigitBox(
                                value = minField,
                                onValueChange = { incoming ->
                                    val updated = applySmartDigits(minField.text, incoming)
                                    minField = updated
                                    val m = updated.text.toIntOrNull()
                                    if (m != null && m in 0..59) {
                                        selectedMin = m
                                    }
                                },
                                onFocusedSelectAll = {
                                    minField = minField.copy(selection = TextRange(0, minField.text.length))
                                },
                                isError = minField.text.isNotEmpty() && !minValid,
                                imeAction = ImeAction.Done,
                                onImeAction = {
                                    if (isValid) onConfirm(resolvedMinuteOfDay())
                                },
                                focusRequester = minFocus
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Minute",
                                fontSize = 11.sp,
                                color = if (minField.text.isNotEmpty() && !minValid) BurstColors.Error else BurstColors.Outline
                            )
                        }

                        if (!is24Hour) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(bottom = 18.dp)
                            ) {
                                listOf(false to "AM", true to "PM").forEach { (pmFlag, label) ->
                                    val selected = isPm == pmFlag
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) BurstColors.Primary else BurstColors.SurfaceLow)
                                            .selectable(
                                                selected = selected,
                                                role = Role.RadioButton,
                                                onClick = {
                                                    if (!selected) {
                                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                        isPm = pmFlag
                                                    }
                                                }
                                            )
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) Color.White else BurstColors.OnSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "Back to scroll wheel",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = BurstColors.Primary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { isTypingMode = false }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                // Quick +/-5m & +/-15m nudges
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(-15, -5, 5, 15).forEach { delta ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(BurstColors.SurfaceLow)
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    val base = if (isValid) resolvedMinuteOfDay() else norm
                                    val shifted = PolarDialMath.mod1440(base + delta)
                                    val sh24 = shifted / 60
                                    isPm = sh24 >= 12
                                    val nextH = if (is24Hour) sh24 else if (sh24 % 12 == 0) 12 else sh24 % 12
                                    val nextM = shifted % 60
                                    selectedHour = nextH
                                    selectedMin = nextM
                                    val nh = "%02d".format(nextH)
                                    val nm = "%02d".format(nextM)
                                    hourField = TextFieldValue(nh, selection = TextRange(nh.length))
                                    minField = TextFieldValue(nm, selection = TextRange(nm.length))
                                }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (delta > 0) "+${delta}m" else "${delta}m",
                                style = TextStyle(
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = BurstColors.OnSurface
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isValid) onConfirm(resolvedMinuteOfDay())
                },
                enabled = isValid,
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

@Composable
private fun WheelNumberPicker(
    items: List<Int>,
    selectedValue: Int,
    onValueChange: (Int) -> Unit,
    onTapSelected: () -> Unit,
    itemHeight: Dp = 44.dp
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val itemHeightPx = with(density) { itemHeight.toPx() }

    val initialIdx = items.indexOf(selectedValue).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIdx)
    val snapFling = rememberSnapFlingBehavior(lazyListState = listState)

    LaunchedEffect(listState, items) {
        snapshotFlow {
            val idx = listState.firstVisibleItemIndex +
                if (listState.firstVisibleItemScrollOffset > itemHeightPx / 2f) 1 else 0
            idx.coerceIn(0, items.lastIndex)
        }
            .distinctUntilChanged()
            .collect { centerIdx ->
                val value = items[centerIdx]
                if (value != selectedValue) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onValueChange(value)
                }
            }
    }

    LaunchedEffect(selectedValue) {
        val targetIdx = items.indexOf(selectedValue)
        if (targetIdx >= 0 && !listState.isScrollInProgress && listState.firstVisibleItemIndex != targetIdx) {
            listState.animateScrollToItem(targetIdx)
        }
    }

    Box(
        modifier = Modifier
            .width(74.dp)
            .height(itemHeight * 3),
        contentAlignment = Alignment.Center
    ) {
        // Center selection highlight band
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight)
                .clip(RoundedCornerShape(14.dp))
                .background(BurstColors.PrimaryFixed.copy(alpha = 0.28f))
                .border(1.5.dp, BurstColors.Primary.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
        )

        LazyColumn(
            state = listState,
            flingBehavior = snapFling,
            contentPadding = PaddingValues(vertical = itemHeight),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            items(items.size, key = { items[it] }) { idx ->
                val item = items[idx]
                val isSelected = item == selectedValue
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (isSelected) {
                                onTapSelected()
                            } else {
                                scope.launch { listState.animateScrollToItem(idx) }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "%02d".format(item),
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = if (isSelected) 26.sp else 18.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (isSelected) BurstColors.OnSurface else BurstColors.Outline.copy(alpha = 0.55f)
                    )
                }
            }
        }
    }
}

private fun findInsertedDigit(previous: String, updated: String): Char {
    for (i in previous.indices) {
        if (i < updated.length && updated[i] != previous[i]) {
            return updated[i]
        }
    }
    return updated.last()
}

@Composable
private fun TimeDigitBox(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onFocusedSelectAll: () -> Unit,
    isError: Boolean,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    focusRequester: FocusRequester
) {
    var isFocused by remember { mutableStateOf(false) }
    val borderColor = when {
        isError -> BurstColors.Error
        isFocused -> BurstColors.Primary
        else -> BurstColors.SubtleHairline
    }
    val bgColor = if (isFocused) BurstColors.PrimaryFixed.copy(alpha = 0.22f) else BurstColors.SurfaceLowest

    Box(
        modifier = Modifier
            .width(78.dp)
            .height(62.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(if (isFocused || isError) 2.dp else 1.5.dp, borderColor, RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = imeAction
            ),
            keyboardActions = KeyboardActions(
                onNext = { onImeAction() },
                onDone = { onImeAction() }
            ),
            cursorBrush = SolidColor(BurstColors.Primary),
            textStyle = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = BurstColors.OnSurface,
                textAlign = TextAlign.Center,
                fontFeatureSettings = "tnum"
            ),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onFocusChanged { state ->
                    val becameFocused = state.isFocused && !isFocused
                    isFocused = state.isFocused
                    if (becameFocused) onFocusedSelectAll()
                }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveClusterCard(
    cluster: AlarmCluster,
    nowMinuteOfDay: Int,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleCluster: () -> Unit,
    onToggleInstance: (Long) -> Unit,
    onToggleRepeatDay: (Int) -> Unit,
    onToggleCascade: () -> Unit,
    onTapTime: () -> Unit,
    onTapLabel: () -> Unit,
    onEditOnDial: () -> Unit,
    onDelete: () -> Unit
) {
    val is24Hour = LocalIs24Hour.current
    val view = LocalView.current
    val scheduleSummary = remember(cluster.repeatDays, cluster.firstMinute, nowMinuteOfDay) {
        PolarDialMath.formatRepeatSummary(cluster.repeatDays, cluster.firstMinute, nowMinuteOfDay)
    }
    val subtitleWithLabel = if (cluster.label.isNotBlank()) {
        "${cluster.label} · $scheduleSummary"
    } else {
        scheduleSummary
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (cluster.isEnabled) 1f else 0.60f)
            .shadow(3.dp, RoundedCornerShape(28.dp), ambientColor = Color(0x0B1A1C1B))
            .clip(RoundedCornerShape(28.dp))
            .background(BurstColors.SurfaceLowest)
            .border(1.dp, BurstColors.SubtleHairline.copy(alpha = 0.7f), RoundedCornerShape(28.dp))
            .clickable(onClick = onToggleExpand)
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!cluster.isBurst) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(BurstColors.SurfaceLow),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = null,
                            tint = BurstColors.OnSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .then(
                                        if (isExpanded) {
                                            Modifier.clickable(
                                                role = Role.Button,
                                                onClickLabel = "Edit alarm time",
                                                onClick = onTapTime
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(horizontal = 3.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = PolarDialMath.formatTime(cluster.firstMinute, is24Hour),
                                    style = TextStyle(
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 24.sp,
                                        letterSpacing = (-0.5).sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = BurstColors.OnSurface
                                )
                                if (isExpanded) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit time",
                                        tint = BurstColors.Outline.copy(alpha = 0.7f),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(BurstColors.SurfaceHigh)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Single",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = BurstColors.OnSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = subtitleWithLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = BurstColors.OnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .then(
                                if (isExpanded) {
                                    Modifier.clickable(
                                        role = Role.Button,
                                        onClickLabel = "Edit burst start time",
                                        onClick = onTapTime
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = PolarDialMath.formatTime(cluster.firstMinute, is24Hour),
                            style = TextStyle(
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = if (is24Hour) 26.sp else 21.sp,
                                letterSpacing = (-0.7).sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = BurstColors.OnSurface
                        )
                        Text(
                            text = "→",
                            fontSize = 17.sp,
                            color = BurstColors.SurfaceDim
                        )
                        Text(
                            text = PolarDialMath.formatTime(cluster.lastMinute, is24Hour),
                            style = TextStyle(
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = if (is24Hour) 26.sp else 21.sp,
                                letterSpacing = (-0.7).sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = BurstColors.OnSurface
                        )
                        if (isExpanded) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit start time",
                                tint = BurstColors.Outline.copy(alpha = 0.7f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val burstBadgeText = if (cluster.enabledCount < cluster.instances.size) {
                            "${cluster.enabledCount}/${cluster.instances.size} · ${cluster.intervalMinutes}m"
                        } else {
                            "${cluster.instances.size} × ${cluster.intervalMinutes}m"
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(BurstColors.PrimaryFixed.copy(alpha = 0.65f))
                                .padding(horizontal = 9.dp, vertical = 2.5.dp)
                        ) {
                            Text(
                                text = burstBadgeText,
                                style = TextStyle(
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.5.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = BurstColors.OnPrimaryFixedVariant
                            )
                        }
                        Text(
                            text = subtitleWithLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = BurstColors.OnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BurstSwitch(
                    checked = cluster.isEnabled,
                    onCheckedChange = { onToggleCluster() }
                )
                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "Collapse details" else "Expand details",
                    tint = BurstColors.Outline,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(modifier = Modifier.padding(top = 16.dp)) {
                HorizontalDivider(color = BurstColors.SurfaceLow)

                if (cluster.isBurst) {
                    Spacer(modifier = Modifier.height(14.dp))

                    // BURST TIMELINE header
                    Text(
                        text = "BURST TIMELINE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp,
                        color = BurstColors.Outline
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Stitch Clean Pill Flow (no messy borders on skipped items)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        cluster.instances.forEachIndexed { idx, inst ->
                            val isFinal = idx == cluster.instances.lastIndex && cluster.isBurst
                            val chipBg = when {
                                !inst.isEnabled -> Color.Transparent
                                isFinal -> BurstColors.PrimaryFixed.copy(alpha = 0.50f)
                                else -> BurstColors.SurfaceLow
                            }
                            val chipBorder = if (inst.isEnabled && isFinal) {
                                BurstColors.Primary.copy(alpha = 0.22f)
                            } else {
                                Color.Transparent
                            }

                            Column(
                                modifier = Modifier
                                    .alpha(if (inst.isEnabled) 1f else 0.42f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(chipBg)
                                    .border(1.dp, chipBorder, RoundedCornerShape(16.dp))
                                    .clickable { onToggleInstance(inst.id) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = PolarDialMath.formatTime(inst.minuteOfDay, is24Hour),
                                    style = TextStyle(
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = if (isFinal && inst.isEnabled) FontWeight.SemiBold else FontWeight.Medium,
                                        fontSize = 12.sp,
                                        fontFeatureSettings = "tnum",
                                        textDecoration = if (inst.isEnabled) TextDecoration.None else TextDecoration.LineThrough
                                    ),
                                    color = when {
                                        !inst.isEnabled -> BurstColors.Outline
                                        isFinal -> BurstColors.OnPrimaryFixedVariant
                                        else -> BurstColors.OnSurface
                                    }
                                )
                                Spacer(modifier = Modifier.height(5.dp))
                                Box(
                                    modifier = Modifier
                                        .size(5.5.dp)
                                        .clip(CircleShape)
                                        .background(if (inst.isEnabled) BurstColors.Primary else BurstColors.SurfaceDim)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Inline Label chip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(BurstColors.SurfaceLow)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "Edit alarm label",
                            onClick = onTapLabel
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Label,
                        contentDescription = null,
                        tint = if (cluster.label.isNotBlank()) BurstColors.Primary else BurstColors.Outline,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = cluster.label.ifBlank { "Add label" },
                        fontSize = 13.sp,
                        fontWeight = if (cluster.label.isNotBlank()) FontWeight.Medium else FontWeight.Normal,
                        color = if (cluster.label.isNotBlank()) BurstColors.OnSurface else BurstColors.OnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit label",
                        tint = BurstColors.Outline,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Weekday Repeat Chips (Mon..Sun; empty = one-shot Today/Tomorrow)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "REPEAT",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.8.sp,
                            color = BurstColors.Outline
                        )
                        Text(
                            text = if (cluster.repeatDays.isEmpty()) "One-shot ($scheduleSummary)" else scheduleSummary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (cluster.repeatDays.isNotEmpty()) BurstColors.Primary else BurstColors.OnSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val days = listOf(
                            Triple(2, "M", "Monday"),
                            Triple(3, "T", "Tuesday"),
                            Triple(4, "W", "Wednesday"),
                            Triple(5, "T", "Thursday"),
                            Triple(6, "F", "Friday"),
                            Triple(7, "S", "Saturday"),
                            Triple(1, "S", "Sunday")
                        )
                        days.forEach { (calDay, letter, fullName) ->
                            val selected = calDay in cluster.repeatDays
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
                                            onToggleRepeatDay(calDay)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) BurstColors.Primary else BurstColors.SurfaceLow),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = letter,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) BurstColors.OnPrimary else BurstColors.OnSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (cluster.isBurst) {
                    Spacer(modifier = Modifier.height(12.dp))

                    // Dedicated Auto-cancel rest toggle row (bursts only)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (cluster.autoCancelRemaining) BurstColors.EmeraldTint else BurstColors.SurfaceLow)
                            .border(
                                1.dp,
                                if (cluster.autoCancelRemaining) BurstColors.EmeraldBorder else Color.Transparent,
                                RoundedCornerShape(14.dp)
                            )
                            .toggleable(
                                value = cluster.autoCancelRemaining,
                                role = Role.Checkbox,
                                onValueChange = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onToggleCascade()
                                }
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (cluster.autoCancelRemaining) Icons.Rounded.TaskAlt else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (cluster.autoCancelRemaining) BurstColors.EmeraldIcon else BurstColors.Outline,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cancel remaining on dismiss",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (cluster.autoCancelRemaining) BurstColors.EmeraldInk else BurstColors.OnSurface
                            )
                            Text(
                                text = "Stop later alarms in this burst once you dismiss one",
                                fontSize = 11.sp,
                                color = if (cluster.autoCancelRemaining) {
                                    BurstColors.EmeraldInk.copy(alpha = 0.78f)
                                } else {
                                    BurstColors.OnSurfaceVariant
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Clean 2-action footer: Edit on dial + Delete
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(CircleShape)
                            .background(BurstColors.SurfaceLow)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Edit on dial",
                                onClick = onEditOnDial
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = BurstColors.OnSurface,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Edit on dial",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BurstColors.OnSurface
                        )
                    }

                    Row(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(CircleShape)
                            .background(BurstColors.ErrorContainer)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Delete alarm",
                                onClick = onDelete
                            )
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = BurstColors.Error,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Delete",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BurstColors.Error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchivedClusterRow(
    cluster: AlarmCluster,
    onRearm: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(BurstColors.SurfaceLow)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(BurstColors.SurfaceHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = BurstColors.Outline,
                    modifier = Modifier.size(17.dp)
                )
            }
            Column {
                val is24Hour = LocalIs24Hour.current
                Text(
                    text = if (cluster.isBurst) {
                        "${PolarDialMath.formatTime(cluster.firstMinute, is24Hour)} → ${PolarDialMath.formatTime(cluster.lastMinute, is24Hour)}"
                    } else {
                        PolarDialMath.formatTime(cluster.firstMinute, is24Hour)
                    },
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.5.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = BurstColors.OnSurface
                )
                Text(
                    text = cluster.archiveReason ?: "Completed",
                    fontSize = 11.5.sp,
                    color = BurstColors.OnSurfaceVariant
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .shadow(1.5.dp, CircleShape, ambientColor = Color(0x0E1A1C1B))
                    .clip(CircleShape)
                    .background(BurstColors.SurfaceLowest)
                    .clickable(onClick = onRearm)
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "Re-arm",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = BurstColors.OnSurface
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(BurstColors.ErrorContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete archived alarm",
                        tint = BurstColors.Error,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AlarmLabelDialog(
    initialLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val useLandscapeModal = rememberUseLandscapeModalLayout()
    var draft by rememberSaveable(initialLabel) { mutableStateOf(initialLabel) }

    @Composable
    fun LabelInputField() {
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it.take(40) },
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
            trailingIcon = if (draft.isNotEmpty()) {
                {
                    IconButton(onClick = { draft = "" }) {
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
            keyboardActions = KeyboardActions(onDone = { onConfirm(draft.trim()) }),
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (useLandscapeModal) {
        AdaptiveWideModalDialog(
            onDismissRequest = onDismiss,
            maxDialogWidth = 440.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Alarm Label",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BurstColors.OnSurface
                )
                LabelInputField()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = BurstColors.OnSurfaceVariant)
                    }
                    Button(
                        onClick = { onConfirm(draft.trim()) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BurstColors.Primary,
                            contentColor = BurstColors.OnPrimary
                        )
                    ) {
                        Text("Save", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = BurstColors.Surface,
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = "Alarm Label",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BurstColors.OnSurface
                )
            },
            text = { LabelInputField() },
            confirmButton = {
                Button(
                    onClick = { onConfirm(draft.trim()) },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BurstColors.Primary,
                        contentColor = BurstColors.OnPrimary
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
}
