package com.roiguri.burstalarm.ui.alarms

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.alarm.AlarmPermissionStatus
import com.roiguri.burstalarm.model.TimeFormatMode
import com.roiguri.burstalarm.ui.theme.AppThemeMode
import com.roiguri.burstalarm.ui.theme.BurstColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    showImUpButton: Boolean,
    maxBurstAlarms: Int,
    themeMode: AppThemeMode,
    timeFormatMode: TimeFormatMode,
    alarmSoundTitle: String,
    permissionStatus: AlarmPermissionStatus,
    onToggleShowImUpButton: (Boolean) -> Unit,
    onSelectMaxBurstAlarms: (Int) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectTimeFormatMode: (TimeFormatMode) -> Unit,
    onPickAlarmSound: () -> Unit,
    onFixPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val view = LocalView.current
    val context = LocalContext.current
    val appVersion = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }
    val scrollState = rememberScrollState()

    // Prevents M3 ModalBottomSheet from entering an upward fling/spring oscillation loop
    // when the user drags the sheet down and flicks back up while the inner list is at top.
    val antiBounceNestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                // Absorb stray upward overscroll (available.y < 0) so it does not re-trigger sheet spring
                return if (available.y < 0f) Offset(0f, available.y) else Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                // Absorb upward residual fling velocity (available.y < 0) at top/bottom bounds
                return if (available.y < 0f) Velocity(0f, available.y) else Velocity.Zero
            }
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
                .fillMaxHeight(0.82f)
                .navigationBarsPadding()
        ) {
            // Pinned Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Settings",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.OnSurface
                    )
                    Text(
                        text = "Sound, dial behavior & appearance",
                        fontSize = 12.5.sp,
                        color = BurstColors.OnSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(BurstColors.SurfaceHigh)
                        .clickable(
                            role = Role.Button,
                            onClick = onDismiss
                        )
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Done",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.OnSurface
                    )
                }
            }

            HorizontalDivider(color = BurstColors.SubtleHairline)

            // Scrollable Settings Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .nestedScroll(antiBounceNestedScroll)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp)
                    .padding(top = 18.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // ── ALARMS ───────────────────────────────────────────────────────
                SettingsSection(title = "ALARMS") {
                    // Alarm Sound picker
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onPickAlarmSound)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(icon = Icons.Rounded.MusicNote)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Alarm Sound",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BurstColors.OnSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = alarmSoundTitle,
                                fontSize = 12.5.sp,
                                color = BurstColors.OnSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Choose alarm sound",
                            tint = BurstColors.Outline,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    SettingsInsetDivider()

                    // "I'm Up" Button toggle (full row clickable)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Switch) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onToggleShowImUpButton(!showImUpButton)
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(icon = Icons.Rounded.WbSunny)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = "\"I'm Up\" Button",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BurstColors.OnSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Add a button while ringing to cancel the rest of the burst.",
                                fontSize = 12.5.sp,
                                lineHeight = 16.5.sp,
                                color = BurstColors.OnSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showImUpButton,
                            onCheckedChange = { checked ->
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onToggleShowImUpButton(checked)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = BurstColors.Primary,
                                uncheckedThumbColor = BurstColors.SurfaceLowest,
                                uncheckedTrackColor = BurstColors.SurfaceHighest,
                                uncheckedBorderColor = BurstColors.Outline.copy(alpha = 0.25f)
                            )
                        )
                    }
                }

                // ── DIAL & BURSTS ────────────────────────────────────────────────
                SettingsSection(title = "DIAL & BURSTS") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SettingsIconBadge(icon = Icons.Rounded.Bolt)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Max Burst Alarms",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BurstColors.OnSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Maximum alarms you can pull in one burst.",
                                    fontSize = 12.5.sp,
                                    color = BurstColors.OnSurfaceVariant
                                )
                            }
                        }
                        BurstSegmentedControl(
                            options = listOf(6, 10, 16, 24),
                            selected = maxBurstAlarms,
                            labelFor = { "${it}×" },
                            onSelect = { cap ->
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelectMaxBurstAlarms(cap)
                            }
                        )
                    }
                }

                // ── DISPLAY ──────────────────────────────────────────────────────
                SettingsSection(title = "DISPLAY") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SettingsIconBadge(icon = Icons.Rounded.DarkMode)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Appearance",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BurstColors.OnSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Applies across the dial and ringing screen.",
                                    fontSize = 12.5.sp,
                                    color = BurstColors.OnSurfaceVariant
                                )
                            }
                        }
                        BurstSegmentedControl(
                            options = AppThemeMode.entries,
                            selected = themeMode,
                            labelFor = { it.label },
                            onSelect = { mode ->
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelectThemeMode(mode)
                            }
                        )
                    }

                    SettingsInsetDivider()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SettingsIconBadge(icon = Icons.Rounded.Schedule)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Time Format",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BurstColors.OnSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Consistent across the dial, alarm list, and ringing screen.",
                                    fontSize = 12.5.sp,
                                    color = BurstColors.OnSurfaceVariant
                                )
                            }
                        }
                        BurstSegmentedControl(
                            options = TimeFormatMode.entries,
                            selected = timeFormatMode,
                            labelFor = { it.label },
                            onSelect = { mode ->
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelectTimeFormatMode(mode)
                            }
                        )
                    }
                }

                // ── RELIABILITY ──────────────────────────────────────────────────
                SettingsSection(title = "RELIABILITY") {
                    val hasIssues = permissionStatus.hasMissingPermissions
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (hasIssues) {
                                    Modifier.clickable(onClick = onFixPermission)
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(
                            icon = if (hasIssues) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                            containerColor = if (hasIssues) {
                                BurstColors.Primary.copy(alpha = 0.14f)
                            } else {
                                BurstColors.EmeraldTint
                            },
                            iconTint = if (hasIssues) BurstColors.Primary else BurstColors.EmeraldIcon
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Alarm Permissions",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BurstColors.OnSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (hasIssues) {
                                    permissionStatus.headline
                                } else {
                                    "Notifications, exact alarms & lock screen ready"
                                },
                                fontSize = 12.5.sp,
                                color = if (hasIssues) BurstColors.Primary else BurstColors.OnSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (hasIssues) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(BurstColors.Primary)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Fix",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        } else {
                            Text(
                                text = "All set",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BurstColors.EmeraldIcon
                            )
                        }
                    }
                }

                // Subtle Version Footer
                if (appVersion.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Burst Alarm · v$appVersion",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = BurstColors.Outline.copy(alpha = 0.75f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            color = BurstColors.Outline,
            modifier = Modifier.padding(start = 6.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(BurstColors.SurfaceLowest)
                .border(1.dp, BurstColors.SubtleHairline, RoundedCornerShape(24.dp)),
            content = content
        )
    }
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    containerColor: Color = BurstColors.SurfaceLow,
    iconTint: Color = BurstColors.OnSurfaceVariant
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsInsetDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 66.dp, end = 16.dp),
        thickness = 0.75.dp,
        color = BurstColors.SubtleHairline
    )
}

@Composable
private fun <T> BurstSegmentedControl(
    options: List<T>,
    selected: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(BurstColors.SurfaceLow)
            .border(0.75.dp, BurstColors.SubtleHairline, CircleShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) BurstColors.Primary else Color.Transparent,
                animationSpec = tween(durationMillis = 160),
                label = "segmentBg"
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) Color.White else BurstColors.OnSurfaceVariant,
                animationSpec = tween(durationMillis = 160),
                label = "segmentText"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(bgColor)
                    .clickable(
                        role = Role.RadioButton,
                        onClick = { if (!isSelected) onSelect(option) }
                    )
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelFor(option),
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = textColor,
                    maxLines = 1
                )
            }
        }
    }
}
