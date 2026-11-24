package com.roiguri.burstalarm.ui.alarms

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.model.AlarmCluster
import com.roiguri.burstalarm.ui.theme.BurstColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BurstsSheet(
    activeClusters: List<AlarmCluster>,
    archivedClusters: List<AlarmCluster>,
    onDismiss: () -> Unit,
    onToggleCluster: (Long) -> Unit,
    onToggleInstance: (Long, Long) -> Unit,
    onToggleCascade: (Long) -> Unit,
    onArchiveCluster: (Long) -> Unit,
    onRearmCluster: (Long) -> Unit,
    onSimulateRinging: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var expandedIds by remember { mutableStateOf(setOf(activeClusters.firstOrNull()?.id ?: -1L)) }
    var historyOpen by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BurstColors.WarmCanvas,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bursts",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = BurstColors.Ink
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(BurstColors.SurfaceContainer)
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Done",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = BurstColors.Ink
                    )
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (activeClusters.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No active bursts. Sweep the dial to arm one.",
                                fontSize = 13.sp,
                                color = BurstColors.InkSubtle
                            )
                        }
                    }
                } else {
                    items(activeClusters, key = { it.id }) { cluster ->
                        val isExpanded = cluster.id in expandedIds
                        ActiveClusterCard(
                            cluster = cluster,
                            isExpanded = isExpanded,
                            onToggleExpand = {
                                expandedIds = if (isExpanded) expandedIds - cluster.id else expandedIds + cluster.id
                            },
                            onToggleCluster = { onToggleCluster(cluster.id) },
                            onToggleInstance = { instId -> onToggleInstance(cluster.id, instId) },
                            onToggleCascade = { onToggleCascade(cluster.id) },
                            onArchive = { onArchiveCluster(cluster.id) },
                            onRingNow = { onSimulateRinging(cluster.id) }
                        )
                    }
                }

                // Collapsible History / Recent Drawer
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(BurstColors.SurfaceLow)
                            .clickable { historyOpen = !historyOpen }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent (${archivedClusters.size})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = BurstColors.InkMuted
                        )
                        Icon(
                            imageVector = if (historyOpen) Icons.Rounded.KeyboardArrowDown else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = BurstColors.InkSubtle,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (historyOpen) {
                    items(archivedClusters, key = { "arch_${it.id}" }) { cluster ->
                        ArchivedClusterRow(
                            cluster = cluster,
                            onRearm = { onRearmCluster(cluster.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveClusterCard(
    cluster: AlarmCluster,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleCluster: () -> Unit,
    onToggleInstance: (Long) -> Unit,
    onToggleCascade: () -> Unit,
    onArchive: () -> Unit,
    onRingNow: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (cluster.isEnabled) 1f else 0.6f)
            .clip(RoundedCornerShape(26.dp))
            .background(if (cluster.isEnabled) BurstColors.SurfaceLowest else BurstColors.SurfaceLow)
            .clickable(onClick = onToggleExpand)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (cluster.isBurst) {
                        "${PolarDialMath.formatTime24h(cluster.firstMinute)} → ${PolarDialMath.formatTime24h(cluster.lastMinute)}"
                    } else {
                        PolarDialMath.formatTime24h(cluster.firstMinute)
                    },
                    fontSize = 18.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    color = BurstColors.Ink
                )
                Text(
                    text = if (cluster.isBurst) {
                        "${cluster.enabledCount} alarms @ ${cluster.intervalMinutes}m"
                    } else {
                        "Single alarm"
                    },
                    fontSize = 12.sp,
                    color = BurstColors.InkMuted
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(BurstColors.SurfaceLow)
                        .clickable(onClick = onRingNow),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Simulate ringing",
                        tint = BurstColors.InkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Switch(
                    checked = cluster.isEnabled,
                    onCheckedChange = { onToggleCluster() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = BurstColors.Terracotta,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = BurstColors.SurfaceHigh,
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                HorizontalDivider(color = BurstColors.SurfaceLow)
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    cluster.instances.forEach { inst ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(BurstColors.WarmCanvas)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = PolarDialMath.formatTime24h(inst.minuteOfDay),
                                fontSize = 14.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = if (inst.isEnabled) BurstColors.Ink else BurstColors.InkSubtle,
                                textDecoration = if (inst.isEnabled) TextDecoration.None else TextDecoration.LineThrough
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (inst.isEnabled) BurstColors.TerracottaContainer
                                        else BurstColors.SurfaceHigh
                                    )
                                    .clickable { onToggleInstance(inst.id) }
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = if (inst.isEnabled) "ON" else "OFF",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (inst.isEnabled) BurstColors.OnTerracottaContainer else BurstColors.InkMuted
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (cluster.autoCancelRemaining) "✓ Auto-cancel remaining" else "○ Auto-cancel remaining",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = BurstColors.InkMuted,
                        modifier = Modifier.clickable(onClick = onToggleCascade)
                    )
                    Text(
                        text = "Archive",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = BurstColors.InkSubtle,
                        modifier = Modifier.clickable(onClick = onArchive)
                    )
                }
            }
        }
    }
}

@Composable
private fun ArchivedClusterRow(
    cluster: AlarmCluster,
    onRearm: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(BurstColors.SurfaceLowest)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = if (cluster.isBurst) {
                    "${PolarDialMath.formatTime24h(cluster.firstMinute)} → ${PolarDialMath.formatTime24h(cluster.lastMinute)}"
                } else {
                    PolarDialMath.formatTime24h(cluster.firstMinute)
                },
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = BurstColors.Ink
            )
            Text(
                text = cluster.archiveReason ?: "Completed",
                fontSize = 11.sp,
                color = BurstColors.InkSubtle
            )
        }
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(BurstColors.SurfaceContainer)
                .clickable(onClick = onRearm)
                .padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Text(
                text = "Re-arm",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = BurstColors.Ink
            )
        }
    }
}
