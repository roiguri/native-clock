package com.roiguri.burstalarm.ui.alarms

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.model.BurstPreset
import com.roiguri.burstalarm.model.DialState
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val is24Hour = LocalIs24Hour.current
    var expandedSlot by remember(initialExpandedSlot) { mutableIntStateOf(initialExpandedSlot) }
    var pendingClearPinnedSlot by remember { mutableStateOf<Pair<Int, BurstPreset>?>(null) }
    var pendingOverwritePinnedSlot by remember { mutableStateOf<Pair<Int, BurstPreset>?>(null) }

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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BurstColors.Surface,
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = "Edit Presets",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.4).sp,
                        color = BurstColors.OnSurface
                    )
                    Text(
                        text = "Pinned stay locked · Unpinned auto-fill",
                        fontSize = 11.5.sp,
                        color = BurstColors.OnSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(BurstColors.SurfaceHigh)
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Done",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        color = BurstColors.OnSurface
                    )
                }
            }

            HorizontalDivider(color = BurstColors.SurfaceLow)
            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 32.dp),
                modifier = Modifier.fillMaxWidth()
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
                        onUseCurrentDial = {
                            if (preset != null && preset.isPinned) {
                                pendingOverwritePinnedSlot = idx to preset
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
                        },
                        onUpdate = { updated ->
                            if (updated == null && preset != null && preset.isPinned) {
                                pendingClearPinnedSlot = idx to preset
                            } else {
                                onUpdateSlot(idx, updated)
                            }
                        }
                    )
                }
            }
        }
    }

    val clearTarget = pendingClearPinnedSlot
    if (clearTarget != null) {
        val (slotIdx, targetPreset) = clearTarget
        val presetTitle = targetPreset.label.ifBlank { PolarDialMath.formatTime(targetPreset.startTimeMinutes, is24Hour) }
        AlertDialog(
            onDismissRequest = { pendingClearPinnedSlot = null },
            containerColor = BurstColors.Surface,
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = "Clear pinned preset?",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BurstColors.OnSurface
                )
            },
            text = {
                Text(
                    text = "Remove '$presetTitle' (${PolarDialMath.formatTime(targetPreset.startTimeMinutes, is24Hour)}) from Slot ${slotIdx + 1}?",
                    fontSize = 14.sp,
                    color = BurstColors.OnSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSlot(slotIdx, null)
                        pendingClearPinnedSlot = null
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFBA1A1A),
                        contentColor = Color.White
                    )
                ) {
                    Text("Clear", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingClearPinnedSlot = null }) {
                    Text("Cancel", color = BurstColors.OnSurfaceVariant)
                }
            }
        )
    }
    val overwriteTarget = pendingOverwritePinnedSlot
    if (overwriteTarget != null) {
        val (slotIdx, targetPreset) = overwriteTarget
        val presetTitle = targetPreset.label.ifBlank { PolarDialMath.formatTime(targetPreset.startTimeMinutes, is24Hour) }
        val newTimeStr = PolarDialMath.formatTime(currentDialAlarms.first(), is24Hour)
        AlertDialog(
            onDismissRequest = { pendingOverwritePinnedSlot = null },
            containerColor = BurstColors.Surface,
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = "Overwrite pinned preset?",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BurstColors.OnSurface
                )
            },
            text = {
                Text(
                    text = "Replace '$presetTitle' in Slot ${slotIdx + 1} with $newTimeStr (${currentDialAlarms.size}×${currentDialState.intervalMin}m)?",
                    fontSize = 14.sp,
                    color = BurstColors.OnSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSlot(
                            slotIdx,
                            BurstPreset(
                                startTimeMinutes = currentDialAlarms.first(),
                                count = currentDialAlarms.size.coerceAtMost(maxBurstAlarms),
                                intervalMinutes = currentDialState.intervalMin,
                                isPinned = true,
                                label = targetPreset.label
                            )
                        )
                        expandedSlot = slotIdx
                        pendingOverwritePinnedSlot = null
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BurstColors.Primary,
                        contentColor = Color.White
                    )
                ) {
                    Text("Overwrite", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingOverwritePinnedSlot = null }) {
                    Text("Cancel", color = BurstColors.OnSurfaceVariant)
                }
            }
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
                    tint = BurstColors.Primary,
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
                    color = BurstColors.Primary
                )
            }
        }

        AnimatedVisibility(visible = isExpanded && preset != null) {
            if (preset != null) {
                val presetHour = PolarDialMath.mod1440(preset.startTimeMinutes) / 60
                val presetMin = PolarDialMath.mod1440(preset.startTimeMinutes) % 60
                var labelText by remember(slotIndex) { mutableStateOf(preset.label) }
                var isLabelFocused by remember(slotIndex) { mutableStateOf(false) }
                var hourText by remember(slotIndex) { mutableStateOf("%02d".format(presetHour)) }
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
                LaunchedEffect(preset.startTimeMinutes, isHourFocused, isMinFocused) {
                    val h = PolarDialMath.mod1440(preset.startTimeMinutes) / 60
                    val m = PolarDialMath.mod1440(preset.startTimeMinutes) % 60
                    if (!isHourFocused && hourText.toIntOrNull() != h) hourText = "%02d".format(h)
                    if (!isMinFocused && minText.toIntOrNull() != m) minText = "%02d".format(m)
                }
                LaunchedEffect(preset.count, isCountFocused) {
                    if (!isCountFocused && countText.toIntOrNull() != preset.count) {
                        countText = preset.count.toString()
                    }
                }

                Column(
                    modifier = Modifier.padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = BurstColors.SurfaceLow)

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

                    // Manual Start Time (HH : MM numeric inputs) + quick +/-5m nudges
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
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            CompactNumberBox(
                                value = hourText,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(2)
                                    hourText = digits
                                    val h = digits.toIntOrNull()
                                    if (h != null && h in 0..23) {
                                        onUpdate(
                                            preset.copy(
                                                startTimeMinutes = h * 60 + presetMin,
                                                isPinned = true
                                            )
                                        )
                                    }
                                },
                                onFocusChange = { isHourFocused = it },
                                widthDp = 42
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
                                                startTimeMinutes = presetHour * 60 + m,
                                                isPinned = true
                                            )
                                        )
                                    }
                                },
                                onFocusChange = { isMinFocused = it },
                                widthDp = 42
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            listOf(-5, 5).forEach { delta ->
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(BurstColors.SurfaceLow)
                                        .clickable {
                                            onUpdate(
                                                preset.copy(
                                                    startTimeMinutes = PolarDialMath.mod1440(preset.startTimeMinutes + delta),
                                                    isPinned = true
                                                )
                                            )
                                        }
                                        .padding(horizontal = 9.dp, vertical = 6.dp)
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
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Alarms",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = BurstColors.OnSurfaceVariant
                            )
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (preset.count > 1) {
                                            onUpdate(preset.copy(count = preset.count - 1, isPinned = true))
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(BurstColors.SurfaceLow),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Fewer alarms", modifier = Modifier.size(15.dp))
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
                                widthDp = 38
                            )
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (preset.count < maxBurstAlarms) {
                                            onUpdate(preset.copy(count = preset.count + 1, isPinned = true))
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(BurstColors.SurfaceLow),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "More alarms", modifier = Modifier.size(15.dp))
                                }
                            }
                        }

                        // Interval selector pills (3m / 5m / 10m)
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf(3, 5, 10).forEach { step ->
                                val active = preset.intervalMinutes == step
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) BurstColors.Primary else BurstColors.SurfaceLow)
                                        .clickable {
                                            onUpdate(preset.copy(intervalMinutes = step, isPinned = true))
                                        }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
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
                                .clickable { onUpdate(preset.copy(isPinned = !preset.isPinned)) }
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
