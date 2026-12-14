package com.roiguri.burstalarm.ui.alarms

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.alarm.AlarmPermissionStatus
import com.roiguri.burstalarm.model.TimeFormatMode
import com.roiguri.burstalarm.ui.AdaptiveLayoutMath
import com.roiguri.burstalarm.ui.AdaptiveWideModalDialog
import com.roiguri.burstalarm.ui.BurstWindowLayout
import com.roiguri.burstalarm.ui.designsystem.BurstIconBadge
import com.roiguri.burstalarm.ui.designsystem.BurstInsetDivider
import com.roiguri.burstalarm.ui.designsystem.BurstSectionCard
import com.roiguri.burstalarm.ui.designsystem.BurstSegmentedControl
import com.roiguri.burstalarm.ui.designsystem.BurstSheetHeader
import com.roiguri.burstalarm.ui.designsystem.BurstSwitch
import com.roiguri.burstalarm.ui.designsystem.BurstTokens
import com.roiguri.burstalarm.ui.designsystem.rememberAntiBounceSheetNestedScroll
import com.roiguri.burstalarm.ui.rememberUseLandscapeModalLayout
import com.roiguri.burstalarm.ui.theme.AppThemeMode
import com.roiguri.burstalarm.ui.theme.BurstColors

/**
 * Full-screen Settings destination hosted in the main 3-tab navigation shell.
 * Adapts cleanly across portrait, centered tablet, and 2-column landscape layouts.
 */
@Composable
fun SettingsScreen(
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appVersion = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(BurstColors.Surface)
    ) {
        val windowLayout = AdaptiveLayoutMath.resolveWindowLayout(maxWidth.value, maxHeight.value)
        val isWide = windowLayout.isWideHorizontal
        val isCompactLandscape = windowLayout == BurstWindowLayout.LANDSCAPE_COMPACT

        if (isWide) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isCompactLandscape) 18.dp else 24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (isCompactLandscape) 8.dp else 14.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Settings",
                        fontSize = if (isCompactLandscape) 20.sp else 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.4).sp,
                        color = BurstColors.OnSurface
                    )
                    Text(
                        text = "Sound, dial behavior & appearance",
                        fontSize = 12.5.sp,
                        color = BurstColors.OnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 12.dp else 18.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 10.dp else 16.dp)
                    ) {
                        AlarmsSettingsSection(
                            alarmSoundTitle = alarmSoundTitle,
                            showImUpButton = showImUpButton,
                            compact = isCompactLandscape,
                            onPickAlarmSound = onPickAlarmSound,
                            onToggleShowImUpButton = onToggleShowImUpButton
                        )
                        DialBurstsSettingsSection(
                            maxBurstAlarms = maxBurstAlarms,
                            compact = isCompactLandscape,
                            onSelectMaxBurstAlarms = onSelectMaxBurstAlarms
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 10.dp else 16.dp)
                    ) {
                        DisplaySettingsSection(
                            themeMode = themeMode,
                            timeFormatMode = timeFormatMode,
                            compact = isCompactLandscape,
                            onSelectThemeMode = onSelectThemeMode,
                            onSelectTimeFormatMode = onSelectTimeFormatMode
                        )
                        ReliabilitySettingsSection(
                            permissionStatus = permissionStatus,
                            compact = isCompactLandscape,
                            onFixPermission = onFixPermission
                        )
                        if (appVersion.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 4.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Text(
                                    text = "Burst Alarm · v$appVersion",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = BurstColors.Outline.copy(alpha = 0.75f)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val horizontalPad = if (windowLayout == BurstWindowLayout.MEDIUM_CENTERED) {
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
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = horizontalPad)
                        .padding(top = 12.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Settings",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.4).sp,
                            color = BurstColors.OnSurface
                        )
                        Text(
                            text = "Sound, dial behavior & appearance",
                            fontSize = 13.sp,
                            color = BurstColors.OnSurfaceVariant
                        )
                    }

                    AlarmsSettingsSection(
                        alarmSoundTitle = alarmSoundTitle,
                        showImUpButton = showImUpButton,
                        compact = false,
                        onPickAlarmSound = onPickAlarmSound,
                        onToggleShowImUpButton = onToggleShowImUpButton
                    )

                    DialBurstsSettingsSection(
                        maxBurstAlarms = maxBurstAlarms,
                        compact = false,
                        onSelectMaxBurstAlarms = onSelectMaxBurstAlarms
                    )

                    DisplaySettingsSection(
                        themeMode = themeMode,
                        timeFormatMode = timeFormatMode,
                        compact = false,
                        onSelectThemeMode = onSelectThemeMode,
                        onSelectTimeFormatMode = onSelectTimeFormatMode
                    )

                    ReliabilitySettingsSection(
                        permissionStatus = permissionStatus,
                        compact = false,
                        onFixPermission = onFixPermission
                    )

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
}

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
    val context = LocalContext.current
    val appVersion = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }
    val useLandscapeModal = rememberUseLandscapeModalLayout()

    if (useLandscapeModal) {
        AdaptiveWideModalDialog(
            onDismissRequest = onDismiss,
            maxDialogWidth = 740.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                BurstSheetHeader(
                    title = "Settings",
                    subtitle = "Sound, dial behavior & appearance",
                    compact = true,
                    onDone = onDismiss
                )

                // 2-Column Landscape Settings Grid (zero scroll on standard phones, scrollable safety net)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = BurstTokens.SheetPaddingHorizontalCompact, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AlarmsSettingsSection(
                            alarmSoundTitle = alarmSoundTitle,
                            showImUpButton = showImUpButton,
                            compact = true,
                            onPickAlarmSound = onPickAlarmSound,
                            onToggleShowImUpButton = onToggleShowImUpButton
                        )
                        DialBurstsSettingsSection(
                            maxBurstAlarms = maxBurstAlarms,
                            compact = true,
                            onSelectMaxBurstAlarms = onSelectMaxBurstAlarms
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DisplaySettingsSection(
                            themeMode = themeMode,
                            timeFormatMode = timeFormatMode,
                            compact = true,
                            onSelectThemeMode = onSelectThemeMode,
                            onSelectTimeFormatMode = onSelectTimeFormatMode
                        )
                        ReliabilitySettingsSection(
                            permissionStatus = permissionStatus,
                            compact = true,
                            onFixPermission = onFixPermission
                        )
                        if (appVersion.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 4.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Text(
                                    text = "Burst Alarm · v$appVersion",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = BurstColors.Outline.copy(alpha = 0.75f)
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scrollState = rememberScrollState()
    val antiBounceNestedScroll = rememberAntiBounceSheetNestedScroll()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BurstColors.Surface,
        shape = BurstTokens.SheetTopShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.82f)
                .navigationBarsPadding()
        ) {
            BurstSheetHeader(
                title = "Settings",
                subtitle = "Sound, dial behavior & appearance",
                compact = false,
                onDone = onDismiss
            )

            // Scrollable Settings Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .nestedScroll(antiBounceNestedScroll)
                    .verticalScroll(scrollState)
                    .padding(horizontal = BurstTokens.SheetPaddingHorizontal)
                    .padding(top = 18.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                AlarmsSettingsSection(
                    alarmSoundTitle = alarmSoundTitle,
                    showImUpButton = showImUpButton,
                    compact = false,
                    onPickAlarmSound = onPickAlarmSound,
                    onToggleShowImUpButton = onToggleShowImUpButton
                )

                DialBurstsSettingsSection(
                    maxBurstAlarms = maxBurstAlarms,
                    compact = false,
                    onSelectMaxBurstAlarms = onSelectMaxBurstAlarms
                )

                DisplaySettingsSection(
                    themeMode = themeMode,
                    timeFormatMode = timeFormatMode,
                    compact = false,
                    onSelectThemeMode = onSelectThemeMode,
                    onSelectTimeFormatMode = onSelectTimeFormatMode
                )

                ReliabilitySettingsSection(
                    permissionStatus = permissionStatus,
                    compact = false,
                    onFixPermission = onFixPermission
                )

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
private fun AlarmsSettingsSection(
    alarmSoundTitle: String,
    showImUpButton: Boolean,
    compact: Boolean,
    onPickAlarmSound: () -> Unit,
    onToggleShowImUpButton: (Boolean) -> Unit
) {
    val view = LocalView.current
    val rowPadH = if (compact) 12.dp else 16.dp
    val rowPadV = if (compact) 10.dp else 14.dp
    val titleSize = if (compact) 13.5.sp else 15.sp
    val subSize = if (compact) 11.sp else 12.5.sp

    BurstSectionCard(title = "ALARMS", compact = compact) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onPickAlarmSound)
                .padding(horizontal = rowPadH, vertical = rowPadV),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BurstIconBadge(icon = Icons.Rounded.MusicNote, compact = compact)
            Spacer(modifier = Modifier.width(if (compact) 10.dp else 14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Alarm Sound",
                    fontSize = titleSize,
                    fontWeight = FontWeight.SemiBold,
                    color = BurstColors.OnSurface
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = alarmSoundTitle,
                    fontSize = subSize,
                    color = BurstColors.OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Choose alarm sound",
                tint = BurstColors.Outline,
                modifier = Modifier.size(if (compact) 18.dp else 20.dp)
            )
        }

        BurstInsetDivider(compact = compact)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Switch) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onToggleShowImUpButton(!showImUpButton)
                }
                .padding(horizontal = rowPadH, vertical = rowPadV),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BurstIconBadge(icon = Icons.Rounded.WbSunny, compact = compact)
            Spacer(modifier = Modifier.width(if (compact) 10.dp else 14.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = "\"I'm Up\" Button",
                    fontSize = titleSize,
                    fontWeight = FontWeight.SemiBold,
                    color = BurstColors.OnSurface
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = if (compact) {
                        "Cancel remaining burst while ringing."
                    } else {
                        "Add a button while ringing to cancel the rest of the burst."
                    },
                    fontSize = subSize,
                    lineHeight = if (compact) 14.sp else 16.5.sp,
                    color = BurstColors.OnSurfaceVariant,
                    maxLines = if (compact) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BurstSwitch(
                checked = showImUpButton,
                onCheckedChange = onToggleShowImUpButton
            )
        }
    }
}

@Composable
private fun DialBurstsSettingsSection(
    maxBurstAlarms: Int,
    compact: Boolean,
    onSelectMaxBurstAlarms: (Int) -> Unit
) {
    BurstSectionCard(title = "DIAL & BURSTS", compact = compact) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 12.dp else 16.dp,
                    vertical = if (compact) 10.dp else 14.dp
                ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BurstIconBadge(icon = Icons.Rounded.Bolt, compact = compact)
                Spacer(modifier = Modifier.width(if (compact) 10.dp else 14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Max Burst Alarms",
                        fontSize = if (compact) 13.5.sp else 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.OnSurface
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = "Maximum alarms you can pull in one burst.",
                        fontSize = if (compact) 11.sp else 12.5.sp,
                        color = BurstColors.OnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            BurstSegmentedControl(
                options = listOf(6, 10, 16, 24),
                selected = maxBurstAlarms,
                labelFor = { "${it}×" },
                compact = compact,
                onSelect = onSelectMaxBurstAlarms
            )
        }
    }
}

@Composable
private fun DisplaySettingsSection(
    themeMode: AppThemeMode,
    timeFormatMode: TimeFormatMode,
    compact: Boolean,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectTimeFormatMode: (TimeFormatMode) -> Unit
) {
    BurstSectionCard(title = "DISPLAY", compact = compact) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 12.dp else 16.dp,
                    vertical = if (compact) 10.dp else 14.dp
                ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BurstIconBadge(icon = Icons.Rounded.DarkMode, compact = compact)
                Spacer(modifier = Modifier.width(if (compact) 10.dp else 14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Appearance",
                        fontSize = if (compact) 13.5.sp else 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.OnSurface
                    )
                    if (!compact) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Applies across the dial and ringing screen.",
                            fontSize = 12.5.sp,
                            color = BurstColors.OnSurfaceVariant
                        )
                    }
                }
            }
            BurstSegmentedControl(
                options = AppThemeMode.entries,
                selected = themeMode,
                labelFor = { it.label },
                compact = compact,
                onSelect = onSelectThemeMode
            )
        }

        BurstInsetDivider(compact = compact)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 12.dp else 16.dp,
                    vertical = if (compact) 10.dp else 14.dp
                ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BurstIconBadge(icon = Icons.Rounded.Schedule, compact = compact)
                Spacer(modifier = Modifier.width(if (compact) 10.dp else 14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Time Format",
                        fontSize = if (compact) 13.5.sp else 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.OnSurface
                    )
                    if (!compact) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Consistent across the dial, alarm list, and ringing screen.",
                            fontSize = 12.5.sp,
                            color = BurstColors.OnSurfaceVariant
                        )
                    }
                }
            }
            BurstSegmentedControl(
                options = TimeFormatMode.entries,
                selected = timeFormatMode,
                labelFor = { it.label },
                compact = compact,
                onSelect = onSelectTimeFormatMode
            )
        }
    }
}

@Composable
private fun ReliabilitySettingsSection(
    permissionStatus: AlarmPermissionStatus,
    compact: Boolean,
    onFixPermission: () -> Unit
) {
    BurstSectionCard(title = "RELIABILITY", compact = compact) {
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
                .padding(
                    horizontal = if (compact) 12.dp else 16.dp,
                    vertical = if (compact) 10.dp else 14.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BurstIconBadge(
                icon = if (hasIssues) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                containerColor = if (hasIssues) {
                    BurstColors.Primary.copy(alpha = 0.14f)
                } else {
                    BurstColors.EmeraldTint
                },
                iconTint = if (hasIssues) BurstColors.Primary else BurstColors.EmeraldIcon,
                compact = compact
            )
            Spacer(modifier = Modifier.width(if (compact) 10.dp else 14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Alarm Permissions",
                    fontSize = if (compact) 13.5.sp else 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BurstColors.OnSurface
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = if (hasIssues) {
                        permissionStatus.headline
                    } else {
                        "Notifications, exact alarms & lock screen ready"
                    },
                    fontSize = if (compact) 11.sp else 12.5.sp,
                    color = if (hasIssues) BurstColors.Primary else BurstColors.OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            if (hasIssues) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(BurstColors.Primary)
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Fix",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            } else {
                Text(
                    text = "All set",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BurstColors.EmeraldIcon
                )
            }
        }
    }
}
