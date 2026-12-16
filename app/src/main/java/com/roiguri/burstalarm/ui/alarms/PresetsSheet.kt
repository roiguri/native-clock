package com.roiguri.burstalarm.ui.alarms

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.model.BurstPreset
import com.roiguri.burstalarm.model.DialState
import com.roiguri.burstalarm.ui.AdaptiveWideModalDialog
import com.roiguri.burstalarm.ui.designsystem.BurstConfirmDialog
import com.roiguri.burstalarm.ui.designsystem.BurstModalBottomSheet
import com.roiguri.burstalarm.ui.designsystem.BurstSheetHeader
import com.roiguri.burstalarm.ui.designsystem.BurstTokens
import com.roiguri.burstalarm.ui.designsystem.rememberAntiBounceSheetNestedScroll
import com.roiguri.burstalarm.ui.rememberUseLandscapeModalLayout
import com.roiguri.burstalarm.ui.theme.BurstColors
import com.roiguri.burstalarm.ui.theme.LocalIs24Hour

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresetsSheet(
    slots: List<BurstPreset?>,
    currentDialState: DialState,
    maxBurstAlarms: Int,
    initialExpandedSlot: Int = 0,
    onUpdateSlot: (Int, BurstPreset?) -> Unit,
    onDismiss: () -> Unit
) {
    val is24Hour = LocalIs24Hour.current
    var expandedSlot by rememberSaveable(initialExpandedSlot) { mutableIntStateOf(initialExpandedSlot) }
    var pendingClearSlotIdx by rememberSaveable { mutableStateOf<Int?>(null) }
    var pendingOverwriteSlotIdx by rememberSaveable { mutableStateOf<Int?>(null) }

    val currentDialAlarms = remember(
        currentDialState.startMin,
        currentDialState.durationMin,
        currentDialState.intervalMin
    ) {
        PolarDialMath.computeClusterAlarms(
            currentDialState.startMin,
            currentDialState.durationMin,
            currentDialState.intervalMin
        )
    }

    val useLandscapeModal = rememberUseLandscapeModalLayout()

    fun handleUseCurrentDial(idx: Int, preset: BurstPreset?) {
        if (preset != null && preset.isPinned) {
            pendingOverwriteSlotIdx = idx
        } else {
            onUpdateSlot(
                idx,
                BurstPreset(
                    startTimeMinutes = currentDialAlarms.first(),
                    count = currentDialAlarms.size.coerceAtMost(maxBurstAlarms),
                    intervalMinutes = currentDialState.intervalMin,
                    isPinned = true,
                    label = preset?.label ?: ""
                )
            )
            expandedSlot = idx
        }
    }

    fun handleUpdatePreset(idx: Int, current: BurstPreset?, updated: BurstPreset?) {
        if (updated == null && current != null && current.isPinned) {
            pendingClearSlotIdx = idx
        } else {
            onUpdateSlot(idx, updated)
        }
    }

    if (useLandscapeModal) {
        val selectedSlot = expandedSlot.coerceIn(0, (slots.size - 1).coerceAtLeast(0))
        val selectedPreset = slots.getOrNull(selectedSlot)

        AdaptiveWideModalDialog(
            onDismissRequest = onDismiss,
            maxDialogWidth = 720.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                BurstSheetHeader(
                    title = "Edit Presets",
                    subtitle = "Pinned stay locked · Unpinned auto-fill",
                    compact = true,
                    onDone = onDismiss
                )

                // Master-Detail 2-Column Presets Editor
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // Left Master Slot List
                    Column(
                        modifier = Modifier
                            .width(204.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        slots.forEachIndexed { idx, preset ->
                            val isSelected = idx == selectedSlot
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isSelected) BurstColors.SurfaceLowest else BurstColors.SurfaceLow)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) BurstColors.Primary else BurstColors.SubtleHairline,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { expandedSlot = idx }
                                    .padding(horizontal = 11.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "SLOT ${idx + 1}",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        color = BurstColors.Outline
                                    )
                                    if (preset?.isPinned == true) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(BurstColors.SecondaryFixed.copy(alpha = 0.65f))
                                                .padding(horizontal = 6.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = "Pinned",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = BurstColors.OnSecondaryFixedVariant
                                            )
                                        }
                                    } else if (preset != null) {
                                        Text(
                                            text = "Auto",
                                            fontSize = 9.5.sp,
                                            color = BurstColors.Outline
                                        )
                                    }
                                }
                                if (preset != null) {
                                    val lbl = preset.label.ifBlank { PolarDialMath.periodLabel(preset.startTimeMinutes) }
                                    Text(
                                        text = "${PolarDialMath.formatTime(preset.startTimeMinutes, is24Hour)} · $lbl",
                                        style = TextStyle(
                                            fontFamily = FontFamily.SansSerif,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = BurstColors.OnSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (preset.count > 1) "${preset.count} alarms every ${preset.intervalMinutes}m" else "Single alarm",
                                        fontSize = 10.5.sp,
                                        color = BurstColors.OnSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Text(
                                        text = "Empty slot",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = BurstColors.Outline
                                    )
                                }
                            }
                        }
                    }

                    // Right Detail Editor Panel
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(BurstColors.SurfaceLowest)
                            .border(1.dp, BurstColors.SubtleHairline, RoundedCornerShape(20.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SLOT ${selectedSlot + 1} DETAILS",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = BurstColors.Outline
                            )
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(BurstColors.PrimaryFixed.copy(alpha = 0.72f))
                                    .clickable { handleUseCurrentDial(selectedSlot, selectedPreset) }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Dialpad,
                                    contentDescription = null,
                                    tint = BurstColors.OnPrimaryFixedVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Use ${PolarDialMath.formatTime(currentDialAlarms.first(), is24Hour)}",
                                    style = TextStyle(
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = BurstColors.OnPrimaryFixedVariant
                                )
                            }
                        }

                        if (selectedPreset == null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Tap \"Use ${PolarDialMath.formatTime(currentDialAlarms.first(), is24Hour)}\" above to save the current dial here.",
                                    fontSize = 12.5.sp,
                                    color = BurstColors.OnSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            PresetSlotEditorFields(
                                slotIndex = selectedSlot,
                                preset = selectedPreset,
                                maxBurstAlarms = maxBurstAlarms,
                                onUpdate = { updated -> handleUpdatePreset(selectedSlot, selectedPreset, updated) }
                            )
                        }
                    }
                }
            }
        }
    } else {
        val antiBounceNestedScroll = rememberAntiBounceSheetNestedScroll()
        BurstModalBottomSheet(
            onDismissRequest = onDismiss
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                BurstSheetHeader(
                    title = "Edit Presets",
                    subtitle = "Pinned stay locked · Unpinned auto-fill",
                    compact = false,
                    onDone = onDismiss
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(
                        start = BurstTokens.SheetPaddingHorizontal,
                        end = BurstTokens.SheetPaddingHorizontal,
                        top = 14.dp,
                        bottom = 32.dp
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .nestedScroll(antiBounceNestedScroll)
                ) {
                    itemsIndexed(slots) { idx, preset ->
                        val isExpanded = expandedSlot == idx
                        PresetSlotEditorCard(
                            slotIndex = idx,
                            preset = preset,
                            isExpanded = isExpanded,
                            currentDialStartMin = currentDialAlarms.first(),
                            maxBurstAlarms = maxBurstAlarms,
                            onToggleExpand = {
                                expandedSlot = if (isExpanded) -1 else idx
                            },
                            onUseCurrentDial = { handleUseCurrentDial(idx, preset) },
                            onUpdate = { updated -> handleUpdatePreset(idx, preset, updated) }
                        )
                    }
                }
            }
        }
    }

    val clearIdx = pendingClearSlotIdx
    val clearPreset = clearIdx?.let { slots.getOrNull(it) }
    if (clearIdx != null && clearPreset != null) {
        val presetTitle = clearPreset.label.ifBlank { PolarDialMath.formatTime(clearPreset.startTimeMinutes, is24Hour) }
        BurstConfirmDialog(
            title = "Clear pinned preset?",
            message = "Remove '$presetTitle' (${PolarDialMath.formatTime(clearPreset.startTimeMinutes, is24Hour)}) from Slot ${clearIdx + 1}?",
            confirmLabel = "Clear",
            destructive = true,
            onConfirm = {
                onUpdateSlot(clearIdx, null)
                pendingClearSlotIdx = null
            },
            onDismiss = { pendingClearSlotIdx = null }
        )
    }
    val overwriteIdx = pendingOverwriteSlotIdx
    val overwritePreset = overwriteIdx?.let { slots.getOrNull(it) }
    if (overwriteIdx != null && overwritePreset != null) {
        val presetTitle = overwritePreset.label.ifBlank { PolarDialMath.formatTime(overwritePreset.startTimeMinutes, is24Hour) }
        val newTimeStr = PolarDialMath.formatTime(currentDialAlarms.first(), is24Hour)
        BurstConfirmDialog(
            title = "Overwrite pinned preset?",
            message = "Replace '$presetTitle' in Slot ${overwriteIdx + 1} with $newTimeStr (${currentDialAlarms.size}×${currentDialState.intervalMin}m)?",
            confirmLabel = "Overwrite",
            destructive = false,
            onConfirm = {
                onUpdateSlot(
                    overwriteIdx,
                    BurstPreset(
                        startTimeMinutes = currentDialAlarms.first(),
                        count = currentDialAlarms.size.coerceAtMost(maxBurstAlarms),
                        intervalMinutes = currentDialState.intervalMin,
                        isPinned = true,
                        label = overwritePreset.label
                    )
                )
                expandedSlot = overwriteIdx
                pendingOverwriteSlotIdx = null
            },
            onDismiss = { pendingOverwriteSlotIdx = null }
        )
    }
}

@Composable
private fun PresetSlotEditorCard(
    slotIndex: Int,
    preset: BurstPreset?,
    isExpanded: Boolean,
    currentDialStartMin: Int,
    maxBurstAlarms: Int,
    onToggleExpand: () -> Unit,
    onUseCurrentDial: () -> Unit,
    onUpdate: (BurstPreset?) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x0B1A1C1B))
            .clip(RoundedCornerShape(24.dp))
            .background(BurstColors.SurfaceLowest)
            .border(
                1.dp,
                if (preset?.isPinned == true) BurstColors.SecondaryContainer.copy(alpha = 0.55f) else BurstColors.SubtleHairline,
                RoundedCornerShape(24.dp)
            )
            .clickable(onClick = onToggleExpand)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "SLOT ${slotIndex + 1}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                        color = BurstColors.Outline
                    )
                    if (preset?.isPinned == true) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(BurstColors.SecondaryFixed.copy(alpha = 0.65f))
                                .padding(horizontal = 7.dp, vertical = 1.5.dp)
                        ) {
                            Text(
                                text = "Pinned",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BurstColors.OnSecondaryFixedVariant
                            )
                        }
                    } else if (preset != null) {
                        Text(
                            text = "· Auto-recent",
                            fontSize = 10.sp,
                            color = BurstColors.Outline
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                if (preset != null) {
                    val is24Hour = LocalIs24Hour.current
                    val displayLabel = preset.label.ifBlank { PolarDialMath.periodLabel(preset.startTimeMinutes) }
                    Text(
                        text = "${PolarDialMath.formatTime(preset.startTimeMinutes, is24Hour)} · $displayLabel",
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = BurstColors.OnSurface
                    )
                    Text(
                        text = if (preset.count > 1) "${preset.count} alarms every ${preset.intervalMinutes}m" else "Single alarm",
                        fontSize = 12.sp,
                        color = BurstColors.OnSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Empty slot",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = BurstColors.Outline
                    )
                }
            }

            // One-tap "Use Dial" pill
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(BurstColors.PrimaryFixed.copy(alpha = 0.7f))
                    .clickable(onClick = onUseCurrentDial)
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Dialpad,
                    contentDescription = null,
                    tint = BurstColors.OnPrimaryFixedVariant,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Use ${PolarDialMath.formatTime(currentDialStartMin, LocalIs24Hour.current)}",
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = BurstColors.OnPrimaryFixedVariant
                )
            }
        }

        AnimatedVisibility(visible = isExpanded && preset != null) {
            if (preset != null) {
                Column(
                    modifier = Modifier.padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = BurstColors.SurfaceLow)
                    PresetSlotEditorFields(
                        slotIndex = slotIndex,
                        preset = preset,
                        maxBurstAlarms = maxBurstAlarms,
                        onUpdate = onUpdate
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetSlotEditorFields(
    slotIndex: Int,
    preset: BurstPreset,
    maxBurstAlarms: Int,
    onUpdate: (BurstPreset?) -> Unit
) {
    val is24Hour = LocalIs24Hour.current
    val view = LocalView.current
    val normMinutes = PolarDialMath.mod1440(preset.startTimeMinutes)
    val presetHour24 = normMinutes / 60
    val presetMin = normMinutes % 60
    val isPm = presetHour24 >= 12
    val displayHour = if (is24Hour) {
        presetHour24
    } else {
        if (presetHour24 % 12 == 0) 12 else presetHour24 % 12
    }

    var labelText by remember(slotIndex) { mutableStateOf(preset.label) }
    var isLabelFocused by remember(slotIndex) { mutableStateOf(false) }
    var hourText by remember(slotIndex, is24Hour) { mutableStateOf("%02d".format(displayHour)) }
    var minText by remember(slotIndex) { mutableStateOf("%02d".format(presetMin)) }
    var countText by remember(slotIndex) { mutableStateOf(preset.count.toString()) }
    var isHourFocused by remember(slotIndex) { mutableStateOf(false) }
    var isMinFocused by remember(slotIndex) { mutableStateOf(false) }
    var isCountFocused by remember(slotIndex) { mutableStateOf(false) }

    LaunchedEffect(preset.label, isLabelFocused) {
        if (!isLabelFocused && labelText != preset.label) {
            labelText = preset.label
        }
    }
    LaunchedEffect(preset.startTimeMinutes, is24Hour, isHourFocused, isMinFocused) {
        val n = PolarDialMath.mod1440(preset.startTimeMinutes)
        val h24 = n / 60
        val hDisplay = if (is24Hour) h24 else if (h24 % 12 == 0) 12 else h24 % 12
        val m = n % 60
        if (!isHourFocused && hourText.toIntOrNull() != hDisplay) hourText = "%02d".format(hDisplay)
        if (!isMinFocused && minText.toIntOrNull() != m) minText = "%02d".format(m)
    }
    LaunchedEffect(preset.count, isCountFocused) {
        if (!isCountFocused && countText.toIntOrNull() != preset.count) {
            countText = preset.count.toString()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Optional custom label field (local synchronous state so fast typing/deleting never drops)
        OutlinedTextField(
            value = labelText,
            onValueChange = { newText ->
                val trimmed = newText.take(18)
                labelText = trimmed
                onUpdate(preset.copy(label = trimmed, isPinned = true))
            },
            label = { Text("Label (optional)", fontSize = 12.sp) },
            placeholder = {
                Text(
                    text = PolarDialMath.periodLabel(preset.startTimeMinutes),
                    fontSize = 13.sp,
                    color = BurstColors.Outline
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BurstColors.Primary,
                unfocusedBorderColor = BurstColors.SubtleHairline,
                focusedLabelColor = BurstColors.Primary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { isLabelFocused = it.isFocused }
        )

        // Manual Start Time (HH : MM numeric inputs + AM/PM in 12h mode) + quick +/-5m nudges
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Start time",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = BurstColors.OnSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CompactNumberBox(
                    value = hourText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(2)
                        hourText = digits
                        val h = digits.toIntOrNull()
                        val validHour24 = when {
                            h == null -> null
                            is24Hour && h in 0..23 -> h
                            !is24Hour && h in 1..12 -> when {
                                h == 12 && !isPm -> 0
                                h == 12 && isPm -> 12
                                isPm -> h + 12
                                else -> h
                            }
                            else -> null
                        }
                        if (validHour24 != null) {
                            onUpdate(
                                preset.copy(
                                    startTimeMinutes = validHour24 * 60 + presetMin,
                                    isPinned = true
                                )
                            )
                        }
                    },
                    onFocusChange = { isHourFocused = it },
                    widthDp = if (is24Hour) 42 else 38
                )
                Text(
                    text = ":",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = BurstColors.OnSurfaceVariant
                )
                CompactNumberBox(
                    value = minText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(2)
                        minText = digits
                        val m = digits.toIntOrNull()
                        if (m != null && m in 0..59) {
                            onUpdate(
                                preset.copy(
                                    startTimeMinutes = presetHour24 * 60 + m,
                                    isPinned = true
                                )
                            )
                        }
                    },
                    onFocusChange = { isMinFocused = it },
                    widthDp = if (is24Hour) 42 else 38
                )
                if (!is24Hour) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(BurstColors.SurfaceLow)
                            .border(0.75.dp, BurstColors.SubtleHairline, CircleShape)
                            .padding(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(false to "AM", true to "PM").forEach { (pmFlag, label) ->
                            val selected = isPm == pmFlag
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) BurstColors.Primary else Color.Transparent)
                                    .selectable(
                                        selected = selected,
                                        role = Role.RadioButton,
                                        onClick = {
                                            if (!selected) {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                onUpdate(
                                                    preset.copy(
                                                        startTimeMinutes = PolarDialMath.mod1440(preset.startTimeMinutes + 720),
                                                        isPinned = true
                                                    )
                                                )
                                            }
                                        }
                                    )
                                    .padding(horizontal = 6.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color.White else BurstColors.OnSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.width(2.dp))
                listOf(-5, 5).forEach { delta ->
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(BurstColors.SurfaceLow)
                            .clickable(role = Role.Button) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onUpdate(
                                    preset.copy(
                                        startTimeMinutes = PolarDialMath.mod1440(preset.startTimeMinutes + delta),
                                        isPinned = true
                                    )
                                )
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (delta > 0) "+5" else "-5",
                            style = TextStyle(
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = BurstColors.OnSurface
                        )
                    }
                }
            }
        }

        // Count (editable number + steppers) & Interval pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "Alarms",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = BurstColors.OnSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) {
                            if (preset.count > 1) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onUpdate(preset.copy(count = preset.count - 1, isPinned = true))
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(BurstColors.SurfaceLow),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Fewer alarms", modifier = Modifier.size(14.dp))
                    }
                }
                CompactNumberBox(
                    value = countText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(2)
                        countText = digits
                        val c = digits.toIntOrNull()
                        if (c != null && c in 1..maxBurstAlarms) {
                            onUpdate(preset.copy(count = c, isPinned = true))
                        }
                    },
                    onFocusChange = { isCountFocused = it },
                    widthDp = 36
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) {
                            if (preset.count < maxBurstAlarms) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onUpdate(preset.copy(count = preset.count + 1, isPinned = true))
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(BurstColors.SurfaceLow),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "More alarms", modifier = Modifier.size(14.dp))
                    }
                }
            }

            // Interval selector pills (3m / 5m / 10m)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(3, 5, 10).forEach { step ->
                    val active = preset.intervalMinutes == step
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) BurstColors.Primary else BurstColors.SurfaceLow)
                            .selectable(
                                selected = active,
                                role = Role.RadioButton,
                                onClick = {
                                    if (!active) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onUpdate(preset.copy(intervalMinutes = step, isPinned = true))
                                    }
                                }
                            )
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "${step}m",
                            style = TextStyle(
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (active) Color.White else BurstColors.OnSurface
                        )
                    }
                }
            }
        }

        // Footer: Pin toggle + Clear slot
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (preset.isPinned) BurstColors.SecondaryFixed.copy(alpha = 0.6f)
                        else BurstColors.SurfaceLow
                    )
                    .toggleable(
                        value = preset.isPinned,
                        role = Role.Checkbox,
                        onValueChange = { nextPinned ->
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onUpdate(preset.copy(isPinned = nextPinned))
                        }
                    )
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = if (preset.isPinned) BurstColors.Primary else BurstColors.Outline,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (preset.isPinned) "Pinned (locked)" else "Pin slot",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (preset.isPinned) BurstColors.OnSecondaryFixed else BurstColors.OnSurfaceVariant
                )
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onUpdate(null) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = BurstColors.OnSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Clear",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = BurstColors.OnSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CompactNumberBox(
    value: String,
    onValueChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    widthDp: Int
) {
    var isFocused by remember { mutableStateOf(false) }
    var fieldValue by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }

    LaunchedEffect(value) {
        if (!isFocused && fieldValue.text != value) {
            fieldValue = TextFieldValue(value, TextRange(value.length))
        }
    }

    Box(
        modifier = Modifier
            .width(widthDp.dp)
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isFocused) BurstColors.PrimaryFixed.copy(alpha = 0.25f) else BurstColors.SurfaceLow)
            .border(
                if (isFocused) 1.5.dp else 1.dp,
                if (isFocused) BurstColors.Primary else BurstColors.SubtleHairline,
                RoundedCornerShape(10.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = fieldValue,
            onValueChange = { incoming ->
                val prev = fieldValue.text
                val digits = incoming.text.filter { it.isDigit() }
                val resolved = when {
                    digits.length <= 2 -> digits
                    prev.length == 2 && digits.length == 3 -> {
                        var inserted = digits.last()
                        for (i in prev.indices) {
                            if (i < digits.length && digits[i] != prev[i]) {
                                inserted = digits[i]
                                break
                            }
                        }
                        inserted.toString()
                    }
                    else -> digits.takeLast(2)
                }
                fieldValue = TextFieldValue(resolved, TextRange(resolved.length))
                onValueChange(resolved)
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            cursorBrush = SolidColor(BurstColors.Primary),
            textStyle = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = BurstColors.OnSurface,
                textAlign = TextAlign.Center,
                fontFeatureSettings = "tnum"
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { state ->
                    val becameFocused = state.isFocused && !isFocused
                    isFocused = state.isFocused
                    onFocusChange(state.isFocused)
                    if (becameFocused) {
                        fieldValue = fieldValue.copy(selection = TextRange(0, fieldValue.text.length))
                    }
                }
        )
    }
}
