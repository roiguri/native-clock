package com.roiguri.burstalarm.ui.timers

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.model.TimerMath
import com.roiguri.burstalarm.model.TimerPreset
import com.roiguri.burstalarm.ui.AdaptiveWideModalDialog
import com.roiguri.burstalarm.ui.designsystem.BurstConfirmDialog
import com.roiguri.burstalarm.ui.designsystem.BurstModalBottomSheet
import com.roiguri.burstalarm.ui.designsystem.BurstSheetHeader
import com.roiguri.burstalarm.ui.designsystem.BurstTokens
import com.roiguri.burstalarm.ui.designsystem.rememberAntiBounceSheetNestedScroll
import com.roiguri.burstalarm.ui.rememberUseLandscapeModalLayout
import com.roiguri.burstalarm.ui.theme.BurstColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerPresetsSheet(
    slots: List<TimerPreset?>,
    recentLabels: List<String>,
    onUpdateSlot: (Int, TimerPreset?) -> Unit,
    onDismiss: () -> Unit
) {
    val useLandscapeModal = rememberUseLandscapeModalLayout()
    var selectedSlot by rememberSaveable { mutableIntStateOf(0) }
    var pendingClearSlot by rememberSaveable { mutableStateOf<Int?>(null) }

    val safeSlot = selectedSlot.coerceIn(0, (slots.size - 1).coerceAtLeast(0))

    if (useLandscapeModal) {
        AdaptiveWideModalDialog(
            onDismissRequest = onDismiss,
            maxDialogWidth = 720.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                BurstSheetHeader(
                    title = "Timer Presets",
                    subtitle = "Automatically sorted by duration",
                    compact = true,
                    onDone = onDismiss
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = BurstTokens.SheetPaddingHorizontalCompact, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(0.85f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        slots.forEachIndexed { idx, preset ->
                            TimerPresetSlotListItem(
                                index = idx,
                                preset = preset,
                                selected = idx == safeSlot,
                                onClick = { selectedSlot = idx }
                            )
                        }
                    }
                    Box(modifier = Modifier.weight(1.15f)) {
                        TimerPresetEditorCard(
                            slotIndex = safeSlot,
                            preset = slots.getOrNull(safeSlot),
                            recentLabels = recentLabels,
                            compact = true,
                            onSave = { onUpdateSlot(safeSlot, it) },
                            onClear = { pendingClearSlot = safeSlot }
                        )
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
                    .fillMaxHeight(0.82f)
                    .navigationBarsPadding()
            ) {
                BurstSheetHeader(
                    title = "Timer Presets",
                    subtitle = "Automatically sorted by duration",
                    compact = false,
                    onDone = onDismiss
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .nestedScroll(antiBounceNestedScroll)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = BurstTokens.SheetPaddingHorizontal)
                        .padding(top = 14.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        slots.forEachIndexed { idx, preset ->
                            val isSel = idx == safeSlot
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isSel) BurstColors.PrimaryFixed else BurstColors.SurfaceLowest)
                                    .border(
                                        1.dp,
                                        if (isSel) BurstColors.Primary else BurstColors.SubtleHairline,
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable { selectedSlot = idx }
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = preset?.let { TimerMath.formatPresetDuration(it.durationSeconds) } ?: "Empty",
                                    style = TextStyle(
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (isSel) BurstColors.OnPrimaryFixed else BurstColors.OnSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    TimerPresetEditorCard(
                        slotIndex = safeSlot,
                        preset = slots.getOrNull(safeSlot),
                        recentLabels = recentLabels,
                        compact = false,
                        onSave = { onUpdateSlot(safeSlot, it) },
                        onClear = { pendingClearSlot = safeSlot }
                    )
                }
            }
        }
    }

    val clearIdx = pendingClearSlot
    val clearPreset = clearIdx?.let { slots.getOrNull(it) }
    if (clearIdx != null && clearPreset != null) {
        val durationLabel = TimerMath.formatPresetDuration(clearPreset.durationSeconds)
        val desc = if (clearPreset.label.isNotBlank()) "'${clearPreset.label}' ($durationLabel)" else durationLabel
        BurstConfirmDialog(
            title = "Clear timer preset?",
            message = "Remove $desc from Slot ${clearIdx + 1}?",
            confirmLabel = "Clear",
            destructive = true,
            onConfirm = {
                onUpdateSlot(clearIdx, null)
                pendingClearSlot = null
            },
            onDismiss = { pendingClearSlot = null }
        )
    }
}

@Composable
private fun TimerPresetSlotListItem(
    index: Int,
    preset: TimerPreset?,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) BurstColors.PrimaryFixed else BurstColors.SurfaceLowest)
            .border(
                1.dp,
                if (selected) BurstColors.Primary else BurstColors.SubtleHairline,
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = preset?.let { TimerMath.formatPresetDuration(it.durationSeconds) } ?: "Empty Slot ${index + 1}",
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = if (selected) BurstColors.OnPrimaryFixed else BurstColors.OnSurface
            )
            if (!preset?.label.isNullOrBlank()) {
                Text(
                    text = preset!!.label,
                    fontSize = 11.5.sp,
                    color = BurstColors.OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (preset != null) {
            // No pin icon — presets are ordered by duration
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimerPresetEditorCard(
    slotIndex: Int,
    preset: TimerPreset?,
    recentLabels: List<String>,
    compact: Boolean,
    onSave: (TimerPreset) -> Unit,
    onClear: () -> Unit
) {
    val view = LocalView.current
    var durationSec by remember(slotIndex, preset) {
        mutableIntStateOf(preset?.durationSeconds ?: 300)
    }
    var label by remember(slotIndex, preset) {
        mutableStateOf(preset?.label.orEmpty())
    }

    val suggestions = remember(label, recentLabels) {
        TimerMath.filterTagSuggestions(label, recentLabels, maxCount = 6)
    }
    val cardShape = RoundedCornerShape(
        if (compact) BurstTokens.SectionCardCornerCompact else BurstTokens.SectionCardCorner
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(BurstColors.SurfaceLowest)
            .border(1.dp, BurstColors.SubtleHairline, cardShape)
            .padding(if (compact) 14.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SLOT ${slotIndex + 1}",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                color = BurstColors.Outline
            )
            if (preset != null) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onClear),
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
                            contentDescription = "Clear slot",
                            tint = BurstColors.Error,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Duration stepper
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(BurstColors.SurfaceLow)
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        val step = if (durationSec <= 60) 15 else 60
                        durationSec = (durationSec - step).coerceAtLeast(15)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease duration", tint = BurstColors.OnSurface)
            }

            Text(
                text = TimerMath.formatPresetDuration(durationSec),
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 24.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = BurstColors.OnSurface
            )

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(BurstColors.SurfaceLow)
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        val step = if (durationSec < 60) 15 else 60
                        durationSec = (durationSec + step).coerceAtMost(TimerMath.MAX_DURATION_SECONDS)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase duration", tint = BurstColors.OnSurface)
            }
        }

        // Quick duration pills
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(30, 60, 180, 300, 600, 900, 1200, 1800).forEach { sec ->
                val isMatch = durationSec == sec
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isMatch) BurstColors.Primary else BurstColors.SurfaceLow)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            durationSec = sec
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = TimerMath.formatPresetDuration(sec),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isMatch) Color.White else BurstColors.OnSurfaceVariant
                    )
                }
            }
        }

        // Optional label with autocomplete chips
        OutlinedTextField(
            value = label,
            onValueChange = { if (it.length <= 28) label = it },
            label = { Text("Tag (optional)") },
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
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                label = tag
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = tag,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = BurstColors.OnSurfaceVariant
                        )
                    }
                }
            }
        }

        Button(
            onClick = {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onSave(TimerPreset(durationSeconds = durationSec, label = label.trim(), isPinned = false))
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = BurstColors.Primary,
                contentColor = Color.White
            )
        ) {
            Text(
                text = "Save Preset",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
