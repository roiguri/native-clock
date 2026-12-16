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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RecordVoiceOver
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import com.roiguri.burstalarm.model.WorkoutConfig
import com.roiguri.burstalarm.model.WorkoutMath
import com.roiguri.burstalarm.model.WorkoutSoundPack
import com.roiguri.burstalarm.ui.AdaptiveWideModalDialog
import com.roiguri.burstalarm.ui.designsystem.BurstConfirmDialog
import com.roiguri.burstalarm.ui.designsystem.BurstFonts
import com.roiguri.burstalarm.ui.designsystem.BurstIconBadge
import com.roiguri.burstalarm.ui.designsystem.BurstModalBottomSheet
import com.roiguri.burstalarm.ui.designsystem.BurstSectionCard
import com.roiguri.burstalarm.ui.designsystem.BurstSheetHeader
import com.roiguri.burstalarm.ui.designsystem.BurstSwitch
import com.roiguri.burstalarm.ui.designsystem.BurstTokens
import com.roiguri.burstalarm.ui.designsystem.rememberAntiBounceSheetNestedScroll
import com.roiguri.burstalarm.ui.rememberUseLandscapeModalLayout
import com.roiguri.burstalarm.ui.theme.BurstColors
import com.roiguri.burstalarm.workout.WorkoutCuePlayer
import com.roiguri.burstalarm.workout.WorkoutCueType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class WorkoutTileField(
    val title: String,
    val isDuration: Boolean,
    val quickOptions: List<Int>
) {
    WORK("Work Duration", true, listOf(20, 30, 40, 45, 60, 90)),
    REST("Rest Duration", true, listOf(0, 10, 15, 20, 30, 45)),
    PREP("Prep Countdown", true, listOf(0, 5, 10, 15)),
    CYCLE_REST("Cycle Rest", true, listOf(0, 30, 60, 90, 120)),
    SETS("Number of Sets", false, listOf(3, 4, 5, 6, 8, 10)),
    CYCLES("Number of Cycles", false, listOf(1, 2, 3, 4, 5))
}

/**
 * Timer-style tactile numeric keypad sheet for editing any Workout Builder duration or count tile.
 * Eliminates the system keyboard and colon typing: tap digits (e.g. 1-3-0 -> 01:30) or quick chips.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkoutDirectEditDialog(
    field: WorkoutTileField,
    currentValue: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val useLandscapeModal = rememberUseLandscapeModalLayout()
    val clockFont = BurstFonts.rememberExpressiveClockFont(weight = 640, width = 106f)
    val noFontPad = remember { PlatformTextStyle(includeFontPadding = false) }

    val initialDigits = remember(field, currentValue) {
        if (field.isDuration) {
            val m = (currentValue / 60).coerceIn(0, 59)
            val s = (currentValue % 60).coerceIn(0, 59)
            "%02d%02d".format(m, s).trimStart('0')
        } else {
            currentValue.coerceAtLeast(0).toString().trimStart('0')
        }
    }
    var rawDigits by remember(field, currentValue) { mutableStateOf(initialDigits) }
    var replaceOnNextDigit by remember(field, currentValue) { mutableStateOf(true) }

    val maxDigits = if (field.isDuration) 4 else 2

    fun appendKey(key: String) {
        val base = if (replaceOnNextDigit) "" else rawDigits
        replaceOnNextDigit = false
        val combined = (base + key).trimStart('0')
        if (combined.length <= maxDigits) {
            rawDigits = combined
        }
    }

    fun backspaceKey() {
        replaceOnNextDigit = false
        if (rawDigits.isNotEmpty()) {
            rawDigits = rawDigits.dropLast(1)
        }
    }

    fun currentParsedValue(): Int {
        if (field.isDuration) {
            val padded = rawDigits.padStart(4, '0')
            val m = padded.substring(0, 2).toInt()
            val s = padded.substring(2, 4).toInt()
            return (m * 60 + s).coerceIn(0, WorkoutMath.MAX_PHASE_SEC)
        }
        return (rawDigits.toIntOrNull() ?: 0).coerceIn(0, 99)
    }

    val accentColor = when (field) {
        WorkoutTileField.WORK -> BurstColors.Primary
        WorkoutTileField.REST, WorkoutTileField.CYCLE_REST -> BurstColors.Tertiary
        WorkoutTileField.PREP -> BurstColors.Secondary
        WorkoutTileField.SETS, WorkoutTileField.CYCLES -> BurstColors.Primary
    }
    val onAccentColor = when (field) {
        WorkoutTileField.WORK -> BurstColors.OnPrimary
        WorkoutTileField.REST, WorkoutTileField.CYCLE_REST -> BurstColors.OnTertiary
        WorkoutTileField.PREP -> BurstColors.OnSecondary
        WorkoutTileField.SETS, WorkoutTileField.CYCLES -> BurstColors.OnPrimary
    }
    val accentTint = when (field) {
        WorkoutTileField.WORK -> BurstColors.PrimaryFixed
        WorkoutTileField.REST, WorkoutTileField.CYCLE_REST -> BurstColors.TertiaryFixed
        WorkoutTileField.PREP -> BurstColors.SecondaryFixed
        WorkoutTileField.SETS, WorkoutTileField.CYCLES -> BurstColors.PrimaryFixed
    }
    val accentOnTint = when (field) {
        WorkoutTileField.WORK -> BurstColors.OnPrimaryFixed
        WorkoutTileField.REST, WorkoutTileField.CYCLE_REST -> BurstColors.OnTertiaryFixed
        WorkoutTileField.PREP -> BurstColors.OnSecondaryFixed
        WorkoutTileField.SETS, WorkoutTileField.CYCLES -> BurstColors.OnPrimaryFixed
    }

    val parsedVal = currentParsedValue()
    val canApply = when (field) {
        WorkoutTileField.WORK -> parsedVal >= WorkoutMath.MIN_WORK_SEC
        WorkoutTileField.SETS -> parsedVal >= WorkoutMath.MIN_SETS
        WorkoutTileField.CYCLES -> parsedVal >= WorkoutMath.MIN_CYCLES
        else -> true
    }

    @Composable
    fun ReadoutAndPresets(compact: Boolean) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)
        ) {
            if (field.isDuration) {
                val padded = rawDigits.padStart(4, '0')
                val mm = padded.substring(0, 2)
                val ss = padded.substring(2, 4)
                val isEmpty = rawDigits.isEmpty()
                val digitColor = if (isEmpty) BurstColors.Outline.copy(alpha = 0.72f) else BurstColors.OnSurface
                val colonColor = if (isEmpty) BurstColors.Outline.copy(alpha = 0.62f) else BurstColors.OnSurfaceVariant
                val fSize = if (compact) 42.sp else 54.sp

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = mm,
                            style = TextStyle(
                                fontFamily = clockFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = fSize,
                                fontFeatureSettings = "tnum",
                                platformStyle = noFontPad
                            ),
                            color = digitColor
                        )
                        Text("m", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = BurstColors.Outline)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = ":",
                            style = TextStyle(
                                fontFamily = clockFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = fSize,
                                platformStyle = noFontPad
                            ),
                            color = colonColor
                        )
                        Text(" ", fontSize = 11.5.sp, color = Color.Transparent)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = ss,
                            style = TextStyle(
                                fontFamily = clockFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = fSize,
                                fontFeatureSettings = "tnum",
                                platformStyle = noFontPad
                            ),
                            color = digitColor
                        )
                        Text("s", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = BurstColors.Outline)
                    }
                }
            } else {
                Text(
                    text = parsedVal.toString(),
                    style = TextStyle(
                        fontFamily = clockFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 46.sp else 58.sp,
                        fontFeatureSettings = "tnum",
                        platformStyle = noFontPad
                    ),
                    color = BurstColors.OnSurface
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                field.quickOptions.forEach { opt ->
                    val isSelected = parsedVal == opt
                    val label = if (field.isDuration) WorkoutMath.formatCompactDuration(opt) else opt.toString()
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isSelected) accentTint else BurstColors.SurfaceLow)
                            .border(
                                0.75.dp,
                                if (isSelected) accentColor.copy(alpha = 0.45f) else BurstColors.SubtleHairline,
                                CircleShape
                            )
                            .clickable(role = Role.Button) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onConfirm(opt)
                            }
                            .padding(horizontal = 13.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = label,
                            style = TextStyle(
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (isSelected) accentOnTint else BurstColors.OnSurface
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun Keypad(compact: Boolean) {
        val keySize: Dp = if (compact) 48.dp else 60.dp
        val gap: Dp = if (compact) 8.dp else 12.dp
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf(if (field.isDuration) "00" else "CLR", "0", "DEL")
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(gap),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { key ->
                        val isDel = key == "DEL"
                        val isClr = key == "CLR"
                        Box(
                            modifier = Modifier
                                .size(keySize)
                                .clip(CircleShape)
                                .background(if (isDel || isClr) BurstColors.SurfaceContainer else BurstColors.SurfaceLow)
                                .border(0.75.dp, BurstColors.SubtleHairline, CircleShape)
                                .clickable(role = Role.Button) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    when {
                                        isDel -> backspaceKey()
                                        isClr -> {
                                            rawDigits = ""
                                            replaceOnNextDigit = false
                                        }
                                        else -> appendKey(key)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isDel) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "Backspace",
                                    tint = BurstColors.OnSurfaceVariant,
                                    modifier = Modifier.size(if (compact) 18.dp else 20.dp)
                                )
                            } else {
                                Text(
                                    text = if (isClr) "C" else key,
                                    style = TextStyle(
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = if (compact) 18.sp else 22.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (isClr) BurstColors.OnSurfaceVariant else BurstColors.OnSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun ApplyButton(compact: Boolean) {
        Button(
            onClick = {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onConfirm(parsedVal)
            },
            enabled = canApply,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 44.dp else 50.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = accentColor,
                contentColor = onAccentColor,
                disabledContainerColor = BurstColors.SurfaceHigh,
                disabledContentColor = BurstColors.Outline
            )
        ) {
            Text(
                text = "Apply",
                fontSize = if (compact) 14.sp else 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }

    if (useLandscapeModal) {
        AdaptiveWideModalDialog(onDismissRequest = onDismiss, maxDialogWidth = 640.dp) {
            Column(modifier = Modifier.fillMaxWidth()) {
                BurstSheetHeader(
                    title = field.title,
                    subtitle = if (field.isDuration) "Tap digits (MM:SS) or quick preset" else "Tap a number or quick preset",
                    compact = true,
                    doneLabel = "Cancel",
                    onDone = onDismiss
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ReadoutAndPresets(compact = true)
                        ApplyButton(compact = true)
                    }
                    Box(modifier = Modifier.weight(0.95f), contentAlignment = Alignment.Center) {
                        Keypad(compact = true)
                    }
                }
            }
        }
    } else {
        val antiBounce = rememberAntiBounceSheetNestedScroll()
        BurstModalBottomSheet(
            onDismissRequest = onDismiss
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                BurstSheetHeader(
                    title = field.title,
                    subtitle = if (field.isDuration) "Tap digits (MM:SS) or quick preset" else "Tap a number or quick preset",
                    compact = false,
                    doneLabel = "Cancel",
                    onDone = onDismiss
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .nestedScroll(antiBounce)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = BurstTokens.SheetPaddingHorizontal)
                        .padding(top = 14.dp, bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    ReadoutAndPresets(compact = false)
                    Keypad(compact = false)
                    ApplyButton(compact = false)
                }
            }
        }
    }
}

/**
 * Per-set exercise reminders sheet with live LRU autocomplete chips.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkoutExercisesSheet(
    sets: Int,
    cycles: Int,
    initialExercises: List<String>,
    recentExercises: List<String>,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val useLandscapeModal = rememberUseLandscapeModalLayout()
    val safeSets = sets.coerceIn(WorkoutMath.MIN_SETS, WorkoutMath.MAX_SETS)
    val values = remember(safeSets, initialExercises) {
        mutableStateListOf<String>().apply {
            for (i in 0 until safeSets) {
                add(initialExercises.getOrNull(i).orEmpty())
            }
        }
    }
    var focusedIndex by remember { mutableIntStateOf(0) }

    val activeQuery = values.getOrNull(focusedIndex).orEmpty()
    val suggestions = remember(activeQuery, recentExercises) {
        WorkoutMath.filterExerciseSuggestions(activeQuery, recentExercises, maxCount = 8)
    }

    val subtitle = if (cycles > 1) "Repeats across $cycles cycles" else "Optional reminder shown during each set"

    @Composable
    fun SheetBody(compact: Boolean, modifier: Modifier = Modifier) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) BurstTokens.SheetPaddingHorizontalCompact else BurstTokens.SheetPaddingHorizontal,
                    vertical = if (compact) 12.dp else 16.dp
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            values.forEachIndexed { idx, value ->
                val isFocused = idx == focusedIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(BurstColors.SurfaceLowest)
                        .border(
                            width = if (isFocused) 1.5.dp else 1.dp,
                            color = if (isFocused) BurstColors.Primary else BurstColors.SubtleHairline,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isFocused) BurstColors.PrimaryFixed else BurstColors.SurfaceLow)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "SET ${idx + 1}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp,
                            color = if (isFocused) BurstColors.OnPrimaryFixedVariant else BurstColors.OnSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = value,
                        onValueChange = { if (it.length <= 32) values[idx] = it },
                        placeholder = { Text("Exercise (optional)", fontSize = 14.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { if (it.isFocused) focusedIndex = idx },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                            unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                            focusedTextColor = BurstColors.OnSurface,
                            unfocusedTextColor = BurstColors.OnSurface
                        )
                    )
                }
            }

            if (suggestions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (activeQuery.isBlank()) "RECENT EXERCISES" else "SUGGESTIONS FOR SET ${focusedIndex + 1}",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.9.sp,
                    color = BurstColors.Outline,
                    modifier = Modifier.padding(start = 4.dp)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    suggestions.forEach { suggestion ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(BurstColors.SurfaceLow)
                                .border(0.75.dp, BurstColors.SubtleHairline, CircleShape)
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    if (focusedIndex in values.indices) {
                                        values[focusedIndex] = suggestion
                                        if (focusedIndex + 1 < values.size) {
                                            focusedIndex += 1
                                        }
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = suggestion,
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

    val commitAndClose: () -> Unit = {
        onSave(values.map { it.trim() })
        onDismiss()
    }

    if (useLandscapeModal) {
        AdaptiveWideModalDialog(
            onDismissRequest = commitAndClose,
            maxDialogWidth = 680.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                BurstSheetHeader(
                    title = "Set Exercises",
                    subtitle = subtitle,
                    compact = true,
                    onDone = commitAndClose
                )
                SheetBody(
                    compact = true,
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            }
        }
    } else {
        val antiBounceNestedScroll = rememberAntiBounceSheetNestedScroll()
        BurstModalBottomSheet(
            onDismissRequest = commitAndClose
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.82f)
                    .navigationBarsPadding()
            ) {
                BurstSheetHeader(
                    title = "Set Exercises",
                    subtitle = subtitle,
                    compact = false,
                    onDone = commitAndClose
                )
                SheetBody(
                    compact = false,
                    modifier = Modifier
                        .weight(1f)
                        .nestedScroll(antiBounceNestedScroll)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 20.dp)
                )
            }
        }
    }
}

/**
 * Dialog to save the current workout configuration as a named template.
 */
@Composable
fun SaveWorkoutTemplateDialog(
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val useLandscapeModal = rememberUseLandscapeModalLayout()
    var name by remember(initialName) { mutableStateOf(if (initialName == "Custom") "" else initialName) }

    @Composable
    fun NameField() {
        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= 24) name = it },
            placeholder = { Text("e.g. Core Circuit, Upper HIIT") },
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
    }

    if (useLandscapeModal) {
        AdaptiveWideModalDialog(
            onDismissRequest = onDismiss,
            maxDialogWidth = 480.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Save Workout Template",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = BurstColors.OnSurface
                )
                NameField()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = BurstColors.OnSurfaceVariant)
                    }
                    Button(
                        onClick = { onConfirm(name.trim().ifBlank { "Custom" }) },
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
        title = { Text("Save Workout Template", fontWeight = FontWeight.SemiBold, fontSize = 18.sp) },
        text = { NameField() },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.trim().ifBlank { "Custom" }) },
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

/**
 * Sheet to manage (select or delete) saved workout templates.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutTemplatesSheet(
    templates: List<WorkoutConfig>,
    onSelectTemplate: (WorkoutConfig) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val useLandscapeModal = rememberUseLandscapeModalLayout()
    var pendingDeleteTemplate by remember { mutableStateOf<WorkoutConfig?>(null) }

    @Composable
    fun ListBody(compact: Boolean, modifier: Modifier = Modifier) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) BurstTokens.SheetPaddingHorizontalCompact else BurstTokens.SheetPaddingHorizontal,
                    vertical = 14.dp
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            templates.forEach { template ->
                val totalStr = WorkoutMath.formatTotalDuration(WorkoutMath.totalDurationSeconds(template))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(BurstColors.SurfaceLowest)
                        .border(1.dp, BurstColors.SubtleHairline, RoundedCornerShape(20.dp))
                        .clickable {
                            onSelectTemplate(template)
                            onDismiss()
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = template.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BurstColors.OnSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$totalStr · ${WorkoutMath.summaryBadgeText(template)} · ${WorkoutMath.formatCompactDuration(template.workSec)}/${WorkoutMath.formatCompactDuration(template.restSec)}",
                            fontSize = 12.sp,
                            color = BurstColors.OnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (templates.size > 1) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { pendingDeleteTemplate = template },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(BurstColors.ErrorContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete ${template.name}",
                                    tint = BurstColors.Error,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (useLandscapeModal) {
        AdaptiveWideModalDialog(onDismissRequest = onDismiss, maxDialogWidth = 640.dp) {
            Column(modifier = Modifier.fillMaxWidth()) {
                BurstSheetHeader(
                    title = "Workout Templates",
                    subtitle = "Tap to load into builder",
                    compact = true,
                    onDone = onDismiss
                )
                ListBody(compact = true, modifier = Modifier.verticalScroll(rememberScrollState()))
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
                    .fillMaxHeight(0.75f)
                    .navigationBarsPadding()
            ) {
                BurstSheetHeader(
                    title = "Workout Templates",
                    subtitle = "Tap to load into builder",
                    compact = false,
                    onDone = onDismiss
                )
                ListBody(
                    compact = false,
                    modifier = Modifier
                        .weight(1f)
                        .nestedScroll(antiBounceNestedScroll)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp)
                )
            }
        }
    }

    val deleteTarget = pendingDeleteTemplate
    if (deleteTarget != null) {
        BurstConfirmDialog(
            title = "Delete template?",
            message = "Remove '${deleteTarget.name}' from your saved workouts?",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                onDeleteTemplate(deleteTarget.id)
                pendingDeleteTemplate = null
            },
            onDismiss = { pendingDeleteTemplate = null }
        )
    }
}

/**
 * Clean Workout Sound Mode selector (Race Beeps, Beeps + Voice, Voice Only)
 * plus optional Speak Exercises toggle for Race Beeps mode.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutSoundSheet(
    selectedPack: WorkoutSoundPack,
    speakExercises: Boolean,
    onSelectPack: (WorkoutSoundPack) -> Unit,
    onToggleSpeakExercises: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val useLandscapeModal = rememberUseLandscapeModalLayout()

    @Composable
    fun SoundBody(compact: Boolean, modifier: Modifier = Modifier) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) BurstTokens.SheetPaddingHorizontalCompact else BurstTokens.SheetPaddingHorizontal,
                    vertical = if (compact) 12.dp else 16.dp
                ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp)
        ) {
            WorkoutSoundPack.entries.forEach { pack ->
                val isSelected = pack == selectedPack
                val shape = RoundedCornerShape(if (compact) 18.dp else 22.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(BurstColors.SurfaceLowest)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) BurstColors.Primary else BurstColors.SubtleHairline,
                            shape = shape
                        )
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onSelectPack(pack)
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pack.label,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BurstColors.OnSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = pack.description,
                            fontSize = 12.sp,
                            color = BurstColors.OnSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isSelected) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Selected",
                            tint = BurstColors.Primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            if (selectedPack == WorkoutSoundPack.RACE_BEEPS) {
                BurstSectionCard(title = "VOICE REMINDERS", compact = compact) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Switch) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onToggleSpeakExercises(!speakExercises)
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BurstIconBadge(icon = Icons.Rounded.RecordVoiceOver, compact = compact)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Announce Set Exercises",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BurstColors.OnSurface
                            )
                            Text(
                                text = "Read exercise names & next-up reminders without speaking 3-2-1.",
                                fontSize = 12.sp,
                                color = BurstColors.OnSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        BurstSwitch(
                            checked = speakExercises,
                            onCheckedChange = onToggleSpeakExercises
                        )
                    }
                }
            }
        }
    }

    if (useLandscapeModal) {
        AdaptiveWideModalDialog(onDismissRequest = onDismiss, maxDialogWidth = 640.dp) {
            Column(modifier = Modifier.fillMaxWidth()) {
                BurstSheetHeader(
                    title = "Workout Sounds",
                    subtitle = "Choose audio & voice cues",
                    compact = true,
                    onDone = onDismiss
                )
                SoundBody(compact = true, modifier = Modifier.verticalScroll(rememberScrollState()))
            }
        }
    } else {
        val antiBounce = rememberAntiBounceSheetNestedScroll()
        BurstModalBottomSheet(
            onDismissRequest = onDismiss
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                BurstSheetHeader(
                    title = "Workout Sounds",
                    subtitle = "Choose audio & voice cues",
                    compact = false,
                    onDone = onDismiss
                )
                SoundBody(
                    compact = false,
                    modifier = Modifier
                        .nestedScroll(antiBounce)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp)
                )
            }
        }
    }
}
