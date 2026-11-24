package com.roiguri.burstalarm.ui.alarms

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.model.DialGestureMode
import com.roiguri.burstalarm.model.DialState
import com.roiguri.burstalarm.ui.theme.BurstColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Minimalist 24-Hour Polar Dial with Two-Band Outward Radial Precision:
 * - Tap (< 12dp): Single alarm snapped to 5m
 * - Tangential Sweep (deltaTheta > 10deg): Sweeps a cluster arc spaced every intervalMinutes
 * - Outward Band 1: 5-minute 1:1 fast rotation (terracotta head, strictly collinear with center)
 * - Outward Band 2: Haptic detent + teal head for 1-minute precision (strictly collinear with center)
 * - Slide back onto main ring from either band: Locks exact start minute & sweeps burst clockwise
 */
@Composable
fun PolarDial(
    dialState: DialState,
    onStateChange: (DialState) -> Unit,
    onCycleInterval: () -> Unit,
    modifier: Modifier = Modifier,
    dialSize: Dp = 324.dp
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    val currentDialState by rememberUpdatedState(dialState)
    val currentOnStateChange by rememberUpdatedState(onStateChange)

    var pointerRadiusPx by remember { mutableFloatStateOf(0f) }

    val alarms = remember(dialState.startMin, dialState.durationMin, dialState.intervalMin) {
        PolarDialMath.computeClusterAlarms(
            dialState.startMin,
            dialState.durationMin,
            dialState.intervalMin
        )
    }

    val cardinalPaint = remember(density) {
        Paint().apply {
            isAntiAlias = true
            color = BurstColors.InkSubtle.toArgb()
            textSize = with(density) { 10.sp.toPx() }
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(
                android.graphics.Typeface.MONOSPACE,
                android.graphics.Typeface.BOLD
            )
        }
    }

    val headLabelPaint = remember(density) {
        Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.WHITE
            textSize = with(density) { 8.sp.toPx() }
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(
                android.graphics.Typeface.MONOSPACE,
                android.graphics.Typeface.BOLD
            )
        }
    }

    Box(
        modifier = modifier.size(dialSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(dialSize)
                .pointerInput(Unit) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val ringR = with(density) { 96.dp.toPx() }
                    val minHitR = with(density) { 58.dp.toPx() }
                    val band1Enter = ringR + with(density) { 14.dp.toPx() }
                    val band2Enter = ringR + with(density) { 38.dp.toPx() }
                    val band2Hysteresis = with(density) { 4.dp.toPx() }
                    val tapThresholdPx = with(density) { 12.dp.toPx() }
                    val pullDeltaPx = with(density) { 14.dp.toPx() }
                    val sweepReenterR = ringR + with(density) { 10.dp.toPx() }

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val dx0 = down.position.x - cx
                        val dy0 = down.position.y - cy
                        val r0 = hypot(dx0, dy0)
                        if (r0 < minHitR) return@awaitEachGesture

                        down.consume()
                        val angle0 = atan2(dy0.toDouble(), dx0.toDouble())
                        var lastAngle = angle0
                        var cumAngle = 0.0
                        pointerRadiusPx = r0

                        val rawMin0 = PolarDialMath.radiansToMinutes(angle0)
                        val initialMode = when {
                            r0 > band2Enter -> DialGestureMode.OUTER_1M
                            r0 > band1Enter -> DialGestureMode.OUTER_5M
                            else -> DialGestureMode.TAP_CANDIDATE
                        }
                        val initialStart = if (initialMode == DialGestureMode.OUTER_1M) {
                            PolarDialMath.snapTo1Min(rawMin0)
                        } else {
                            PolarDialMath.snapTo5Min(rawMin0)
                        }

                        var working = currentDialState.copy(
                            startMin = initialStart,
                            durationMin = 0,
                            gesture = initialMode
                        )
                        var lastAlarmCount = 1
                        currentOnStateChange(working)
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()

                            val dx = change.position.x - cx
                            val dy = change.position.y - cy
                            val r = hypot(dx, dy)
                            val angle = atan2(dy.toDouble(), dx.toDouble())
                            pointerRadiusPx = r

                            val disp = hypot(
                                change.position.x - down.position.x,
                                change.position.y - down.position.y
                            )
                            val deltaR = r - r0
                            cumAngle += PolarDialMath.shortestAngleDelta(lastAngle, angle)
                            lastAngle = angle
                            val absDeg = abs(cumAngle * 180.0 / PI)

                            var mode = working.gesture

                            // 1. Disambiguate from TAP_CANDIDATE
                            if (mode == DialGestureMode.TAP_CANDIDATE) {
                                if (r > band1Enter && deltaR > pullDeltaPx && absDeg <= 14.0) {
                                    mode = if (r > band2Enter) {
                                        DialGestureMode.OUTER_1M
                                    } else {
                                        DialGestureMode.OUTER_5M
                                    }
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                } else if (absDeg > 10.0 && disp >= tapThresholdPx) {
                                    mode = DialGestureMode.TANGENTIAL_SWEEP
                                }
                            }

                            // 2. Band 1: 5-minute snap
                            if (mode == DialGestureMode.OUTER_5M) {
                                when {
                                    r > band2Enter -> {
                                        mode = DialGestureMode.OUTER_1M
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    r <= sweepReenterR -> {
                                        mode = DialGestureMode.VERNIER_SWEEP
                                        cumAngle = 0.0
                                        lastAngle = angle
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    else -> {
                                        val snapped5 = PolarDialMath.snapTo5Min(
                                            PolarDialMath.radiansToMinutes(angle)
                                        )
                                        if (snapped5 != working.startMin) {
                                            working = working.copy(startMin = snapped5)
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                }
                            }

                            // 3. Band 2: 1-minute precision
                            if (mode == DialGestureMode.OUTER_1M) {
                                when {
                                    r <= sweepReenterR -> {
                                        mode = DialGestureMode.VERNIER_SWEEP
                                        cumAngle = 0.0
                                        lastAngle = angle
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    r <= band2Enter - band2Hysteresis -> {
                                        mode = DialGestureMode.OUTER_5M
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    else -> {
                                        val exact1 = PolarDialMath.snapTo1Min(
                                            PolarDialMath.radiansToMinutes(angle)
                                        )
                                        if (exact1 != working.startMin) {
                                            working = working.copy(startMin = exact1)
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                }
                            }

                            // 4. Tangential cluster sweep on main ring
                            if (mode == DialGestureMode.TANGENTIAL_SWEEP || mode == DialGestureMode.VERNIER_SWEEP) {
                                val newDur = PolarDialMath.sweptDurationMinutes(
                                    cumAngle,
                                    working.intervalMin
                                )
                                val newCount = PolarDialMath.computeClusterAlarms(
                                    working.startMin,
                                    newDur,
                                    working.intervalMin
                                ).size
                                if (newCount != lastAlarmCount) {
                                    lastAlarmCount = newCount
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                working = working.copy(durationMin = newDur)
                            }

                            working = working.copy(gesture = mode)
                            currentOnStateChange(working)
                        }

                        // Gesture ended
                        val finalState = if (working.gesture == DialGestureMode.TAP_CANDIDATE) {
                            working.copy(durationMin = 0, gesture = DialGestureMode.IDLE)
                        } else {
                            working.copy(gesture = DialGestureMode.IDLE)
                        }
                        currentOnStateChange(finalState)
                    }
                }
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val center = Offset(cx, cy)

            val ringR = 96.dp.toPx()
            val ringThickness = 22.dp.toPx()
            val band1R = 122.dp.toPx()
            val band2Enter = ringR + 38.dp.toPx()
            val band2R = 146.dp.toPx()
            val outerMaxR = 152.dp.toPx()

            val isOuter5 = dialState.gesture == DialGestureMode.OUTER_5M
            val isOuter1 = dialState.gesture == DialGestureMode.OUTER_1M
            val isOuter = isOuter5 || isOuter1

            // Subtle concentric precision guides while pulled outward
            if (isOuter) {
                drawCircle(
                    color = if (isOuter5) BurstColors.Terracotta.copy(alpha = 0.20f) else BurstColors.Ink.copy(alpha = 0.07f),
                    radius = band1R,
                    center = center,
                    style = Stroke(width = if (isOuter5) 2.dp.toPx() else 1.dp.toPx())
                )
                drawCircle(
                    color = if (isOuter1) BurstColors.PrecisionCyan.copy(alpha = 0.24f) else BurstColors.PrecisionCyan.copy(alpha = 0.09f),
                    radius = band2R,
                    center = center,
                    style = Stroke(width = if (isOuter1) 2.dp.toPx() else 1.dp.toPx())
                )
            }

            // Crisp white inner disk
            drawCircle(
                color = BurstColors.SurfaceLowest,
                radius = ringR - ringThickness / 2f - 3.dp.toPx(),
                center = center
            )

            // Base 24h ring track
            drawCircle(
                color = BurstColors.TrackBase,
                radius = ringR,
                center = center,
                style = Stroke(width = ringThickness)
            )

            val arcTopLeft = Offset(cx - ringR, cy - ringR)
            val arcSize = Size(ringR * 2f, ringR * 2f)

            // Night arc shading (20:00 -> 06:00 = 150 degrees)
            drawArc(
                color = BurstColors.NightArcTint,
                startAngle = PolarDialMath.minutesToDegrees(1200),
                sweepAngle = 150f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = ringThickness)
            )

            // Day arc shading (06:00 -> 19:00 = 195 degrees)
            drawArc(
                color = BurstColors.DayArcTint,
                startAngle = PolarDialMath.minutesToDegrees(360),
                sweepAngle = 195f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = ringThickness)
            )

            // 24h ticks & minimalist inner cardinal labels (00, 06, 12, 18)
            for (h in 0 until 24) {
                val ang = PolarDialMath.minutesToRadians(h * 60)
                val isMajor = h % 6 == 0
                val halfLen = if (isMajor) 6.dp.toPx() else 3.dp.toPx()
                val cosA = cos(ang).toFloat()
                val sinA = sin(ang).toFloat()

                drawLine(
                    color = if (isMajor) BurstColors.Ink.copy(alpha = 0.35f) else BurstColors.Ink.copy(alpha = 0.10f),
                    start = Offset(cx + cosA * (ringR - halfLen), cy + sinA * (ringR - halfLen)),
                    end = Offset(cx + cosA * (ringR + halfLen), cy + sinA * (ringR + halfLen)),
                    strokeWidth = if (isMajor) 1.8.dp.toPx() else 1.dp.toPx()
                )

                if (isMajor) {
                    val labelR = ringR - ringThickness / 2f - 12.dp.toPx()
                    val lx = cx + cosA * labelR
                    val ly = cy + sinA * labelR + 3.5.dp.toPx()
                    drawContext.canvas.nativeCanvas.drawText(
                        "%02d".format(h),
                        lx,
                        ly,
                        cardinalPaint
                    )
                }
            }

            // Active swept cluster arc wedge
            val startAngRad = PolarDialMath.minutesToRadians(alarms.first())
            val startDeg = PolarDialMath.minutesToDegrees(alarms.first())
            val sweepDeg = (dialState.durationMin.toFloat() / PolarDialMath.MINUTES_PER_DAY) * 360f

            if (alarms.size > 1) {
                drawArc(
                    color = BurstColors.Terracotta,
                    startAngle = startDeg,
                    sweepAngle = sweepDeg.coerceAtLeast(0.5f),
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = ringThickness - 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Discrete alarm marker dots along the ring
            alarms.forEachIndexed { idx, min ->
                val a = PolarDialMath.minutesToRadians(min)
                val pos = Offset(cx + cos(a).toFloat() * ringR, cy + sin(a).toFloat() * ringR)
                val isFirst = idx == 0
                val isLast = idx == alarms.lastIndex
                val dotR = when {
                    isFirst -> 6.5.dp.toPx()
                    isLast -> 4.8.dp.toPx()
                    else -> 2.6.dp.toPx()
                }
                drawCircle(
                    color = if (isFirst) Color.White else BurstColors.WarmCanvas,
                    radius = dotR,
                    center = pos
                )
                if (isFirst) {
                    drawCircle(
                        color = if (isOuter1) BurstColors.PrecisionCyan else BurstColors.Terracotta,
                        radius = dotR,
                        center = pos,
                        style = Stroke(width = 2.6.dp.toPx())
                    )
                }
            }

            // Strictly collinear radial dragging head (Band 1 = 5m terracotta, Band 2 = 1m teal)
            if (isOuter) {
                val bandColor = if (isOuter1) BurstColors.PrecisionCyan else BurstColors.Terracotta
                val headR = if (isOuter1) {
                    pointerRadiusPx.coerceIn(band2R - 4.dp.toPx(), outerMaxR)
                } else {
                    pointerRadiusPx.coerceIn(band1R - 4.dp.toPx(), band2Enter - 2.dp.toPx())
                }

                // Fine 1-minute ticks around Band 2
                if (isOuter1) {
                    for (off in -10..10) {
                        val ta = startAngRad + (off * 1.5 * PI) / 180.0
                        val half = if (off % 5 == 0) 3.5.dp.toPx() else 2.dp.toPx()
                        val ct = cos(ta).toFloat()
                        val st = sin(ta).toFloat()
                        drawLine(
                            color = if (off == 0) BurstColors.PrecisionCyan else BurstColors.PrecisionCyan.copy(alpha = 0.40f),
                            start = Offset(cx + ct * (band2R - half), cy + st * (band2R - half)),
                            end = Offset(cx + ct * (band2R + half), cy + st * (band2R + half)),
                            strokeWidth = if (off == 0) 2.dp.toPx() else 1.dp.toPx()
                        )
                    }
                }

                val cosS = cos(startAngRad).toFloat()
                val sinS = sin(startAngRad).toFloat()

                // Pure radial tether from main ring dot -> outer dragging head
                drawLine(
                    color = bandColor,
                    start = Offset(cx + cosS * (ringR + 6.5.dp.toPx()), cy + sinS * (ringR + 6.5.dp.toPx())),
                    end = Offset(cx + cosS * headR, cy + sinS * headR),
                    strokeWidth = 2.dp.toPx()
                )

                val headCenter = Offset(cx + cosS * headR, cy + sinS * headR)
                drawCircle(color = bandColor, radius = 10.dp.toPx(), center = headCenter)
                drawCircle(
                    color = Color.White,
                    radius = 10.dp.toPx(),
                    center = headCenter,
                    style = Stroke(width = 2.5.dp.toPx())
                )
                drawContext.canvas.nativeCanvas.drawText(
                    if (isOuter1) "1m" else "5m",
                    headCenter.x,
                    headCenter.y + 3.dp.toPx(),
                    headLabelPaint
                )
            }
        }

        // Minimal Center Hub Readout + Tappable Interval Pill
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val topLabel = when (dialState.gesture) {
                DialGestureMode.OUTER_5M -> "5-min step"
                DialGestureMode.OUTER_1M -> "1-min precision"
                else -> PolarDialMath.periodLabel(alarms.first())
            }
            val topColor = when (dialState.gesture) {
                DialGestureMode.OUTER_5M -> BurstColors.Terracotta
                DialGestureMode.OUTER_1M -> BurstColors.PrecisionCyan
                else -> BurstColors.InkSubtle
            }
            Text(
                text = topLabel,
                fontSize = 11.sp,
                fontWeight = if (dialState.gesture == DialGestureMode.OUTER_5M || dialState.gesture == DialGestureMode.OUTER_1M) {
                    FontWeight.Bold
                } else {
                    FontWeight.SemiBold
                },
                color = topColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (alarms.size > 1) {
                    "${PolarDialMath.formatTime24h(alarms.first())} → ${PolarDialMath.formatTime24h(alarms.last())}"
                } else {
                    PolarDialMath.formatTime24h(alarms.first())
                },
                fontSize = 21.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
                color = BurstColors.Ink
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${alarms.size} ${if (alarms.size == 1) "alarm" else "alarms"}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = BurstColors.InkMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(BurstColors.SurfaceContainer)
                    .clickable(onClick = onCycleInterval)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${dialState.intervalMin}m",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = BurstColors.Ink
                )
            }
        }
    }
}
