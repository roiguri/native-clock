package com.roiguri.burstalarm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.model.AlarmCluster
import com.roiguri.burstalarm.model.AlarmInstance
import com.roiguri.burstalarm.model.AlarmStatus
import com.roiguri.burstalarm.model.BurstPreset
import com.roiguri.burstalarm.model.DialState
import com.roiguri.burstalarm.ui.alarms.AlarmsScreen
import com.roiguri.burstalarm.ui.alarms.BurstsSheet
import com.roiguri.burstalarm.ui.alarms.PolarDialMath
import com.roiguri.burstalarm.ui.alarms.RingingScreen
import com.roiguri.burstalarm.ui.theme.BurstAlarmTheme
import com.roiguri.burstalarm.ui.theme.BurstColors
import kotlinx.coroutines.launch
import java.util.Calendar

private enum class AppTab(val label: String, val icon: ImageVector) {
    ALARMS("Alarms", Icons.Rounded.Alarm),
    CLOCK("Clock", Icons.Rounded.Public),
    TIMERS("Timers", Icons.Rounded.HourglassEmpty),
    STOPWATCH("Stopwatch", Icons.Rounded.Timer)
}

@Composable
fun BurstApp() {
    var selectedTab by remember { mutableStateOf(AppTab.ALARMS) }
    var dialState by remember { mutableStateOf(DialState()) }
    var showBurstsSheet by remember { mutableStateOf(false) }
    var ringingClusterId by remember { mutableStateOf<Long?>(null) }
    var ringingIndex by remember { mutableIntStateOf(0) }
    var nextId by remember { mutableLongStateOf(10L) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var clusters by remember {
        mutableStateOf(
            listOf(
                AlarmCluster(
                    id = 1L,
                    startTimeMinutes = 420,
                    intervalMinutes = 5,
                    isEnabled = true,
                    autoCancelRemaining = true,
                    instances = listOf(420, 425, 430, 435, 440).mapIndexed { i, m ->
                        AlarmInstance(id = 100L + i, minuteOfDay = m)
                    }
                ),
                AlarmCluster(
                    id = 2L,
                    startTimeMinutes = 585,
                    intervalMinutes = 5,
                    isEnabled = true,
                    autoCancelRemaining = true,
                    instances = listOf(AlarmInstance(id = 200L, minuteOfDay = 585))
                ),
                AlarmCluster(
                    id = 3L,
                    startTimeMinutes = 315,
                    intervalMinutes = 5,
                    isEnabled = false,
                    isArchived = true,
                    archiveReason = "Auto-cancelled at #2",
                    instances = listOf(315, 320, 325, 330).mapIndexed { i, m ->
                        AlarmInstance(
                            id = 300L + i,
                            minuteOfDay = m,
                            status = if (i <= 1) AlarmStatus.DISMISSED else AlarmStatus.AUTO_CANCELLED
                        )
                    }
                )
            )
        )
    }

    // Auto-populated from recent bursts, with tap/long-press pinning support
    var presets by remember {
        mutableStateOf(
            listOf(
                BurstPreset(startTimeMinutes = 420, count = 5, intervalMinutes = 5, isPinned = true),
                BurstPreset(startTimeMinutes = 390, count = 6, intervalMinutes = 3, isPinned = false),
                BurstPreset(startTimeMinutes = 480, count = 3, intervalMinutes = 10, isPinned = false)
            )
        )
    }

    fun recordRecentPreset(startMin: Int, count: Int, intervalMin: Int) {
        val incoming = BurstPreset(startMin, count, intervalMin, isPinned = false)
        val existingPinned = presets.find { it.key == incoming.key }?.isPinned == true
        val pinned = presets.filter { it.isPinned && it.key != incoming.key }
        val unpinned = presets.filter { !it.isPinned && it.key != incoming.key }
        presets = if (existingPinned) {
            listOf(incoming.copy(isPinned = true)) + pinned + unpinned
        } else {
            pinned + listOf(incoming) + unpinned
        }.take(6)
    }

    val activeClusters = clusters.filter { !it.isArchived }
    val archivedClusters = clusters.filter { it.isArchived }

    val nextSummary = remember(activeClusters) {
        val enabledMinutes = activeClusters
            .filter { it.isEnabled }
            .flatMap { it.instances }
            .filter { it.isEnabled }
            .map { it.minuteOfDay }
        if (enabledMinutes.isEmpty()) {
            "No alarms"
        } else {
            val cal = Calendar.getInstance()
            val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            var minDelta = Int.MAX_VALUE
            var bestMin = enabledMinutes.first()
            for (m in enabledMinutes) {
                var d = m - nowMin
                if (d <= 0) d += 1440
                if (d < minDelta) {
                    minDelta = d
                    bestMin = m
                }
            }
            "${PolarDialMath.formatTime24h(bestMin)} • ${minDelta / 60}h ${minDelta % 60}m"
        }
    }

    val ringingCluster = ringingClusterId?.let { id -> clusters.find { it.id == id } }
    if (ringingCluster != null) {
        RingingScreen(
            cluster = ringingCluster,
            currentInstanceIndex = ringingIndex,
            onImUpCancelRemaining = {
                val remaining = (ringingCluster.instances.size - ringingIndex - 1).coerceAtLeast(0)
                clusters = clusters.map { c ->
                    if (c.id == ringingCluster.id) {
                        c.copy(
                            isEnabled = false,
                            isArchived = true,
                            archiveReason = if (remaining > 0) "Auto-cancelled at #${ringingIndex + 1}" else "Completed",
                            instances = c.instances.mapIndexed { idx, inst ->
                                when {
                                    idx == ringingIndex -> inst.copy(status = AlarmStatus.DISMISSED)
                                    idx > ringingIndex -> inst.copy(status = AlarmStatus.AUTO_CANCELLED)
                                    else -> inst
                                }
                            }
                        )
                    } else c
                }
                ringingClusterId = null
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (remaining > 0) "$remaining remaining auto-cancelled" else "Burst completed"
                    )
                }
            },
            onSnooze = {
                scope.launch { snackbarHostState.showSnackbar("Snoozed +5m") }
            },
            onDismissCurrent = {
                val hasMore = ringingIndex + 1 < ringingCluster.instances.size
                if (ringingCluster.autoCancelRemaining || !hasMore) {
                    val remaining = (ringingCluster.instances.size - ringingIndex - 1).coerceAtLeast(0)
                    clusters = clusters.map { c ->
                        if (c.id == ringingCluster.id) {
                            c.copy(
                                isEnabled = false,
                                isArchived = true,
                                archiveReason = if (remaining > 0) "Auto-cancelled at #${ringingIndex + 1}" else "Completed"
                            )
                        } else c
                    }
                    ringingClusterId = null
                } else {
                    ringingIndex += 1
                }
            }
        )
        return
    }

    Scaffold(
        containerColor = BurstColors.WarmCanvas,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = BurstColors.SurfaceLow,
                tonalElevation = 0.dp
            ) {
                AppTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { selectedTab = tab },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = BurstColors.OnTerracottaContainer,
                            selectedTextColor = BurstColors.Ink,
                            indicatorColor = BurstColors.TerracottaContainer,
                            unselectedIconColor = BurstColors.InkMuted,
                            unselectedTextColor = BurstColors.InkMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                AppTab.ALARMS -> {
                    AlarmsScreen(
                        dialState = dialState,
                        activeCount = activeClusters.size,
                        nextAlarmSummary = nextSummary,
                        presets = presets,
                        onDialStateChange = { dialState = it },
                        onCycleInterval = {
                            val steps = listOf(3, 5, 10)
                            val nextInt = steps[(steps.indexOf(dialState.intervalMin) + 1) % steps.size]
                            val snappedDur = (dialState.durationMin / nextInt) * nextInt
                            dialState = dialState.copy(intervalMin = nextInt, durationMin = snappedDur)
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
                            val newId = nextId++
                            val newCluster = AlarmCluster(
                                id = newId,
                                startTimeMinutes = alarmMins.first(),
                                intervalMinutes = dialState.intervalMin,
                                instances = alarmMins.mapIndexed { i, m ->
                                    AlarmInstance(id = newId * 100L + i, minuteOfDay = m)
                                }
                            )
                            clusters = listOf(newCluster) + clusters
                            recordRecentPreset(alarmMins.first(), alarmMins.size, dialState.intervalMin)
                            scope.launch {
                                snackbarHostState.showSnackbar("Armed ${alarmMins.size} ${if (alarmMins.size == 1) "alarm" else "alarms"}")
                            }
                        },
                        onApplyPreset = { preset ->
                            val newDur = (preset.count - 1).coerceAtLeast(0) * preset.intervalMinutes
                            dialState = dialState.copy(
                                startMin = preset.startTimeMinutes,
                                intervalMin = preset.intervalMinutes,
                                durationMin = newDur
                            )
                            val alarmMins = PolarDialMath.computeClusterAlarms(
                                preset.startTimeMinutes,
                                newDur,
                                preset.intervalMinutes
                            )
                            val newId = nextId++
                            val newCluster = AlarmCluster(
                                id = newId,
                                startTimeMinutes = preset.startTimeMinutes,
                                intervalMinutes = preset.intervalMinutes,
                                instances = alarmMins.mapIndexed { i, m ->
                                    AlarmInstance(id = newId * 100L + i, minuteOfDay = m)
                                }
                            )
                            clusters = listOf(newCluster) + clusters
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    "Armed ${PolarDialMath.formatTime24h(preset.startTimeMinutes)} (${preset.count}×${preset.intervalMinutes}m)"
                                )
                            }
                        },
                        onTogglePinPreset = { target ->
                            val updated = presets.map {
                                if (it.key == target.key) it.copy(isPinned = !it.isPinned) else it
                            }
                            presets = updated.sortedByDescending { it.isPinned }
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (!target.isPinned) "Pinned preset" else "Unpinned preset"
                                )
                            }
                        },
                        onOpenBurstsSheet = { showBurstsSheet = true },
                        onSimulateRinging = {
                            val target = activeClusters.firstOrNull { it.isBurst }
                                ?: activeClusters.firstOrNull()
                                ?: clusters.first()
                            ringingClusterId = target.id
                            ringingIndex = if (target.instances.size >= 2) 1 else 0
                        }
                    )
                }

                AppTab.CLOCK -> PlaceholderTabScreen(
                    title = "Clock",
                    subtitle = "We'll tailor World Clock to your usage next.",
                    icon = Icons.Rounded.Public
                )

                AppTab.TIMERS -> PlaceholderTabScreen(
                    title = "Timers",
                    subtitle = "We'll tailor Timers to your usage next.",
                    icon = Icons.Rounded.HourglassEmpty
                )

                AppTab.STOPWATCH -> PlaceholderTabScreen(
                    title = "Stopwatch",
                    subtitle = "We'll tailor Stopwatch to your usage next.",
                    icon = Icons.Rounded.Timer
                )
            }
        }
    }

    if (showBurstsSheet) {
        BurstsSheet(
            activeClusters = activeClusters,
            archivedClusters = archivedClusters,
            onDismiss = { showBurstsSheet = false },
            onToggleCluster = { id ->
                clusters = clusters.map { if (it.id == id) it.copy(isEnabled = !it.isEnabled) else it }
            },
            onToggleInstance = { clusterId, instId ->
                clusters = clusters.map { c ->
                    if (c.id == clusterId) {
                        c.copy(instances = c.instances.map { inst ->
                            if (inst.id == instId) inst.copy(isEnabled = !inst.isEnabled) else inst
                        })
                    } else c
                }
            },
            onToggleCascade = { id ->
                clusters = clusters.map {
                    if (it.id == id) it.copy(autoCancelRemaining = !it.autoCancelRemaining) else it
                }
            },
            onArchiveCluster = { id ->
                clusters = clusters.map {
                    if (it.id == id) it.copy(isArchived = true, isEnabled = false, archiveReason = "Archived") else it
                }
            },
            onRearmCluster = { id ->
                clusters = clusters.map {
                    if (it.id == id) {
                        it.copy(
                            isArchived = false,
                            isEnabled = true,
                            archiveReason = null,
                            instances = it.instances.map { inst ->
                                inst.copy(isEnabled = true, status = AlarmStatus.PENDING)
                            }
                        )
                    } else it
                }
            },
            onSimulateRinging = { id ->
                val target = clusters.find { it.id == id } ?: return@BurstsSheet
                showBurstsSheet = false
                ringingClusterId = target.id
                ringingIndex = if (target.instances.size >= 2) 1 else 0
            }
        )
    }
}

@Composable
private fun PlaceholderTabScreen(
    title: String,
    subtitle: String,
    icon: ImageVector
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BurstColors.WarmCanvas)
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(BurstColors.SurfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = BurstColors.InkMuted,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = BurstColors.Ink
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            fontSize = 13.sp,
            color = BurstColors.InkSubtle
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun BurstAppPreview() {
    BurstAlarmTheme {
        BurstApp()
    }
}
