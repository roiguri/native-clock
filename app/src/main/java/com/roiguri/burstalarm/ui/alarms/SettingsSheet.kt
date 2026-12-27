package com.roiguri.burstalarm.ui.alarms

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.alarm.AlarmPermissionHelper
import com.roiguri.burstalarm.alarm.AlarmPermissionStatus
import com.roiguri.burstalarm.alarm.AlarmVolumeStatus
import com.roiguri.burstalarm.model.TimeFormatMode
import com.roiguri.burstalarm.ui.AdaptiveLayoutMath
import com.roiguri.burstalarm.ui.BurstWindowLayout
import com.roiguri.burstalarm.ui.designsystem.BurstIconBadge
import com.roiguri.burstalarm.ui.designsystem.BurstInsetDivider
import com.roiguri.burstalarm.ui.designsystem.BurstSectionCard
import com.roiguri.burstalarm.ui.designsystem.BurstSegmentedControl
import com.roiguri.burstalarm.ui.designsystem.BurstSwitch
import com.roiguri.burstalarm.ui.designsystem.BurstTokens
import com.roiguri.burstalarm.ui.theme.AppThemeMode
import com.roiguri.burstalarm.ui.theme.BurstColors
import kotlin.math.roundToInt

/**
 * Full-screen Settings destination hosted in the main 3-tab navigation shell.
 * Ordered by user priority:
 * - Conditional Permissions alert at top (only shown when a permission is missing)
 * - Sound & Volume
 * - Burst Behavior
 * - Display (Appearance + Time Format)
 * - Quiet App & Battery settings link + version footer
 */
@Composable
fun SettingsScreen(
    showImUpButton: Boolean,
    maxBurstAlarms: Int,
    themeMode: AppThemeMode,
    timeFormatMode: TimeFormatMode,
    alarmSoundTitle: String,
    alarmVolumeStatus: AlarmVolumeStatus,
    permissionStatus: AlarmPermissionStatus,
    onToggleShowImUpButton: (Boolean) -> Unit,
    onSelectMaxBurstAlarms: (Int) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectTimeFormatMode: (TimeFormatMode) -> Unit,
    onPickAlarmSound: () -> Unit,
    onSetAlarmVolume: (Int) -> AlarmVolumeStatus,
    onFixNotifications: () -> Unit,
    onFixExactAlarms: () -> Unit,
    onFixFullScreenIntent: () -> Unit,
    onFixPromotedNotifications: () -> Unit,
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
                        text = "Sound, bursts & appearance",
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
                        if (permissionStatus.hasMissingPermissions) {
                            MissingPermissionsSection(
                                permissionStatus = permissionStatus,
                                compact = isCompactLandscape,
                                onFixNotifications = onFixNotifications,
                                onFixExactAlarms = onFixExactAlarms,
                                onFixFullScreenIntent = onFixFullScreenIntent,
                                onFixPromotedNotifications = onFixPromotedNotifications
                            )
                        }
                        SoundVolumeSettingsSection(
                            alarmSoundTitle = alarmSoundTitle,
                            alarmVolumeStatus = alarmVolumeStatus,
                            compact = isCompactLandscape,
                            onPickAlarmSound = onPickAlarmSound,
                            onSetAlarmVolume = onSetAlarmVolume
                        )
                        BurstBehaviorSettingsSection(
                            showImUpButton = showImUpButton,
                            maxBurstAlarms = maxBurstAlarms,
                            compact = isCompactLandscape,
                            onToggleShowImUpButton = onToggleShowImUpButton,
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
                        SettingsFooter(
                            appVersion = appVersion,
                            alignEnd = true,
                            onOpenAppSettings = { AlarmPermissionHelper.openAppDetailsSettings(context) }
                        )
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
                            text = "Sound, bursts & appearance",
                            fontSize = 13.sp,
                            color = BurstColors.OnSurfaceVariant
                        )
                    }

                    if (permissionStatus.hasMissingPermissions) {
                        MissingPermissionsSection(
                            permissionStatus = permissionStatus,
                            compact = false,
                            onFixNotifications = onFixNotifications,
                            onFixExactAlarms = onFixExactAlarms,
                            onFixFullScreenIntent = onFixFullScreenIntent,
                            onFixPromotedNotifications = onFixPromotedNotifications
                        )
                    }

                    SoundVolumeSettingsSection(
                        alarmSoundTitle = alarmSoundTitle,
                        alarmVolumeStatus = alarmVolumeStatus,
                        compact = false,
                        onPickAlarmSound = onPickAlarmSound,
                        onSetAlarmVolume = onSetAlarmVolume
                    )

                    BurstBehaviorSettingsSection(
                        showImUpButton = showImUpButton,
                        maxBurstAlarms = maxBurstAlarms,
                        compact = false,
                        onToggleShowImUpButton = onToggleShowImUpButton,
                        onSelectMaxBurstAlarms = onSelectMaxBurstAlarms
                    )

                    DisplaySettingsSection(
                        themeMode = themeMode,
                        timeFormatMode = timeFormatMode,
                        compact = false,
                        onSelectThemeMode = onSelectThemeMode,
                        onSelectTimeFormatMode = onSelectTimeFormatMode
                    )

                    SettingsFooter(
                        appVersion = appVersion,
                        alignEnd = false,
                        onOpenAppSettings = { AlarmPermissionHelper.openAppDetailsSettings(context) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MissingPermissionsSection(
    permissionStatus: AlarmPermissionStatus,
    compact: Boolean,
    onFixNotifications: () -> Unit,
    onFixExactAlarms: () -> Unit,
    onFixFullScreenIntent: () -> Unit,
    onFixPromotedNotifications: () -> Unit
) {
    val missingItems = buildList {
        if (!permissionStatus.notificationsGranted) {
            add(Triple("Notifications", "Required for alarm alerts and lock-screen banners", onFixNotifications))
        }
        if (!permissionStatus.exactAlarmGranted) {
            add(Triple("Exact Alarms", "Prevents Android from delaying scheduled bursts", onFixExactAlarms))
        }
        if (!permissionStatus.fullScreenIntentGranted) {
            add(Triple("Lock-Screen Display", "Lets ringing alarms wake and show on lock screen", onFixFullScreenIntent))
        }
        if (!permissionStatus.promotedNotificationsGranted) {
            add(Triple("Live Updates", "Pins alarms and timers to the top of notifications and status bar", onFixPromotedNotifications))
        }
    }
    if (missingItems.isEmpty()) return

    val rowPadH = if (compact) 12.dp else 16.dp
    val rowPadV = if (compact) 10.dp else 14.dp
    val titleSize = if (compact) 13.5.sp else 15.sp
    val subSize = if (compact) 11.sp else 12.5.sp

    BurstSectionCard(title = "ACTION NEEDED", compact = compact) {
        missingItems.forEachIndexed { idx, (title, subtitle, onFix) ->
            if (idx > 0) {
                BurstInsetDivider(compact = compact)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Allow $title",
                        onClick = onFix
                    )
                    .padding(horizontal = rowPadH, vertical = rowPadV),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BurstIconBadge(
                    icon = Icons.Rounded.WarningAmber,
                    containerColor = BurstColors.Primary.copy(alpha = 0.14f),
                    iconTint = BurstColors.Primary,
                    compact = compact
                )
                Spacer(modifier = Modifier.width(if (compact) 10.dp else 14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = titleSize,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.OnSurface
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = subtitle,
                        fontSize = subSize,
                        lineHeight = if (compact) 14.sp else 16.sp,
                        color = BurstColors.OnSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(BurstColors.Primary)
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Allow",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.OnPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun SoundVolumeSettingsSection(
    alarmSoundTitle: String,
    alarmVolumeStatus: AlarmVolumeStatus,
    compact: Boolean,
    onPickAlarmSound: () -> Unit,
    onSetAlarmVolume: (Int) -> AlarmVolumeStatus
) {
    val view = LocalView.current
    val rowPadH = if (compact) 12.dp else 16.dp
    val rowPadV = if (compact) 10.dp else 14.dp
    val titleSize = if (compact) 13.5.sp else 15.sp
    val subSize = if (compact) 11.sp else 12.5.sp

    val maxVol = alarmVolumeStatus.maxVolume.coerceAtLeast(1)
    var sliderPos by remember {
        mutableFloatStateOf(alarmVolumeStatus.currentVolume.toFloat())
    }
    var lastAppliedInt by remember {
        mutableIntStateOf(alarmVolumeStatus.currentVolume)
    }
    var isDragging by remember { mutableStateOf(false) }
    var osClampedBelow by remember { mutableStateOf(false) }

    LaunchedEffect(alarmVolumeStatus.currentVolume) {
        if (!isDragging) {
            sliderPos = alarmVolumeStatus.currentVolume.toFloat()
            lastAppliedInt = alarmVolumeStatus.currentVolume
        }
        if (alarmVolumeStatus.currentVolume < lastAppliedInt) {
            osClampedBelow = false
        }
    }

    val liveInt = sliderPos.roundToInt().coerceIn(0, maxVol)
    val livePercent = ((sliderPos / maxVol.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    val isLiveMuted = liveInt == 0
    val isLiveLow = isLiveMuted || (sliderPos / maxVol.toFloat()) < AlarmVolumeStatus.LOW_VOLUME_THRESHOLD
    val volumeIcon = when {
        isLiveMuted -> Icons.AutoMirrored.Rounded.VolumeOff
        isLiveLow -> Icons.AutoMirrored.Rounded.VolumeDown
        else -> Icons.AutoMirrored.Rounded.VolumeUp
    }
    val volumeAccent = when {
        isLiveMuted -> BurstColors.Primary
        isLiveLow -> BurstColors.Secondary
        else -> BurstColors.Primary
    }

    BurstSectionCard(title = "SOUND & VOLUME", compact = compact) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Choose alarm sound",
                    onClick = onPickAlarmSound
                )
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
                contentDescription = null,
                tint = BurstColors.Outline,
                modifier = Modifier.size(if (compact) 18.dp else 20.dp)
            )
        }

        BurstInsetDivider(compact = compact)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = rowPadH, vertical = rowPadV),
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BurstIconBadge(
                    icon = volumeIcon,
                    containerColor = if (isLiveLow) {
                        volumeAccent.copy(alpha = 0.14f)
                    } else {
                        BurstColors.SurfaceLow
                    },
                    iconTint = if (isLiveLow) volumeAccent else BurstColors.OnSurfaceVariant,
                    compact = compact
                )
                Spacer(modifier = Modifier.width(if (compact) 10.dp else 14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Alarm Volume",
                        fontSize = titleSize,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.OnSurface
                    )
                    if (osClampedBelow) {
                        Text(
                            text = "Use phone volume buttons to go lower.",
                            fontSize = if (compact) 10.5.sp else 11.5.sp,
                            color = BurstColors.OnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            when {
                                isLiveMuted -> BurstColors.PrimaryFixed.copy(alpha = 0.65f)
                                isLiveLow -> BurstColors.SecondaryFixed.copy(alpha = 0.65f)
                                else -> BurstColors.SurfaceLow
                            }
                        )
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (isLiveMuted) "Muted" else "$livePercent%",
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = when {
                            isLiveMuted -> BurstColors.OnPrimaryFixedVariant
                            isLiveLow -> BurstColors.OnSecondaryFixed
                            else -> BurstColors.OnSurface
                        }
                    )
                }
            }

            Slider(
                value = sliderPos,
                onValueChange = { raw ->
                    isDragging = true
                    sliderPos = raw
                    val targetInt = raw.roundToInt().coerceIn(0, maxVol)
                    if (targetInt != lastAppliedInt) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        val actual = onSetAlarmVolume(targetInt)
                        lastAppliedInt = actual.currentVolume
                        osClampedBelow = targetInt < actual.currentVolume
                    }
                },
                onValueChangeFinished = {
                    isDragging = false
                    val targetInt = sliderPos.roundToInt().coerceIn(0, maxVol)
                    val actual = onSetAlarmVolume(targetInt)
                    osClampedBelow = targetInt < actual.currentVolume
                    lastAppliedInt = actual.currentVolume
                    sliderPos = actual.currentVolume.toFloat()
                },
                valueRange = 0f..maxVol.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = BurstColors.Primary,
                    activeTrackColor = BurstColors.Primary,
                    inactiveTrackColor = BurstColors.SurfaceHigh
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun BurstBehaviorSettingsSection(
    showImUpButton: Boolean,
    maxBurstAlarms: Int,
    compact: Boolean,
    onToggleShowImUpButton: (Boolean) -> Unit,
    onSelectMaxBurstAlarms: (Int) -> Unit
) {
    val view = LocalView.current
    val rowPadH = if (compact) 12.dp else 16.dp
    val rowPadV = if (compact) 10.dp else 14.dp
    val titleSize = if (compact) 13.5.sp else 15.sp
    val subSize = if (compact) 11.sp else 12.5.sp

    BurstSectionCard(title = "BURST BEHAVIOR", compact = compact) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = showImUpButton,
                    role = Role.Switch,
                    onValueChange = { next ->
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onToggleShowImUpButton(next)
                    }
                )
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
                        "Extra button while ringing to cancel the rest."
                    } else {
                        "Show a second button while ringing to cancel remaining burst alarms early."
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

        BurstInsetDivider(compact = compact)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = rowPadH, vertical = rowPadV),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BurstIconBadge(icon = Icons.Rounded.Bolt, compact = compact)
                Spacer(modifier = Modifier.width(if (compact) 10.dp else 14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Max Burst Alarms",
                        fontSize = titleSize,
                        fontWeight = FontWeight.SemiBold,
                        color = BurstColors.OnSurface
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = "Maximum alarms you can sweep in one burst.",
                        fontSize = subSize,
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
private fun SettingsFooter(
    appVersion: String,
    alignEnd: Boolean,
    onOpenAppSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(BurstColors.SurfaceLow)
                .border(1.dp, BurstColors.SubtleHairline, CircleShape)
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Open Android app and battery settings",
                    onClick = onOpenAppSettings
                )
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                tint = BurstColors.OnSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "App & battery settings",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = BurstColors.OnSurfaceVariant
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = BurstColors.Outline,
                modifier = Modifier.size(15.dp)
            )
        }

        if (appVersion.isNotBlank()) {
            Text(
                text = "Burst Alarm · v$appVersion",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = BurstColors.Outline.copy(alpha = 0.75f)
            )
        }
    }
}
