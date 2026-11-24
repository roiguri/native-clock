package com.roiguri.burstalarm.ui.alarms

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.model.AlarmCluster
import com.roiguri.burstalarm.ui.theme.BurstColors
import kotlin.math.roundToInt

@Composable
fun RingingScreen(
    cluster: AlarmCluster,
    currentInstanceIndex: Int,
    onImUpCancelRemaining: () -> Unit,
    onSnooze: () -> Unit,
    onDismissCurrent: () -> Unit,
    modifier: Modifier = Modifier
) {
    val total = cluster.instances.size
    val safeIndex = currentInstanceIndex.coerceIn(0, (total - 1).coerceAtLeast(0))
    val currentInst = cluster.instances[safeIndex]
    val remaining = (total - safeIndex - 1).coerceAtLeast(0)
    val volumePct = if (total <= 1) 80 else (35f + (safeIndex.toFloat() / (total - 1)) * 65f).roundToInt()

    val infiniteTransition = rememberInfiniteTransition(label = "ringHalo")
    val haloScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloScale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BurstColors.WarmCanvas)
    ) {
        // Subtle warm breathing ambient halo
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 72.dp)
                .size(260.dp)
                .scale(haloScale)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            BurstColors.Terracotta.copy(alpha = 0.18f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 48.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 36.dp)
            ) {
                Text(
                    text = if (remaining > 0) {
                        "Alarm ${safeIndex + 1} of $total • Next in ${cluster.intervalMinutes}m"
                    } else {
                        "Final alarm (${safeIndex + 1} of $total)"
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BurstColors.OnTerracottaContainer
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = PolarDialMath.formatTime24h(currentInst.minuteOfDay),
                    fontSize = 68.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-2).sp,
                    color = BurstColors.Ink
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "$volumePct% volume",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = BurstColors.InkSubtle
                )
            }

            // Minimalist Cluster Timeline Dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                cluster.instances.indices.forEach { idx ->
                    val isCurrent = idx == safeIndex
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (isCurrent) 24.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isCurrent -> BurstColors.Terracotta
                                    idx < safeIndex -> BurstColors.SurfaceHigh
                                    else -> BurstColors.SurfaceContainer
                                }
                            )
                    )
                }
            }

            // Expressive Ergonomic Actions
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onImUpCancelRemaining,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BurstColors.CascadeTeal,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = if (remaining > 0) {
                            "I'm Up • Cancel $remaining Remaining"
                        } else {
                            "I'm Up • Done"
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onSnooze,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BurstColors.SurfaceContainer,
                            contentColor = BurstColors.Ink
                        )
                    ) {
                        Text("Snooze", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }

                    Button(
                        onClick = onDismissCurrent,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BurstColors.TerracottaContainer,
                            contentColor = BurstColors.OnTerracottaContainer
                        )
                    ) {
                        Text("Dismiss", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}
