package com.roiguri.burstalarm.ui.alarms

import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roiguri.burstalarm.model.DialGestureMode
import com.roiguri.burstalarm.model.DialState
import com.roiguri.burstalarm.ui.theme.BurstColors
import com.roiguri.burstalarm.ui.theme.LocalIs24Hour
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Horological Expressive Single-Ring 12-Hour Polar Dial:
 * - On the wide matte-recessed ring: tap or drag in 5-minute detents to shift start time
 *   while preserving any configured burst (crossing 12 flips AM ↔ PM).
 * - Pull outward past the ring: locks start time & sweeps burst clockwise/counter-clockwise with tethered N× handle.
 * - Center Hub: dedicated circular Set / Update CTA with confirmation feedback and preset-staged pulse.
 */
@Composable
fun PolarDial(
    dialState: DialState,
    maxBurstAlarms: Int = 24,
    isEditing: Boolean = false,
    armConfirmationText: String? = null,
    armFeedbackIsWarning: Boolean = false,
    presetPulseKey: Int = 0,
    onStateChange: (DialState) -> Unit,
    onArmDial: () -> Unit,
    modifier: Modifier = Modifier,
    dialSize: Dp = 356.dp
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val is24Hour = LocalIs24Hour.current

    val currentDialState by rememberUpdatedState(dialState)
    val currentOnStateChange by rememberUpdatedState(onStateChange)
    val currentMaxBurstAlarms by rememberUpdatedState(maxBurstAlarms)

    var pointerRadiusPx by remember { mutableFloatStateOf(0f) }

    val alarms = remember(dialState.startMin, dialState.durationMin, dialState.intervalMin) {
        PolarDialMath.computeClusterAlarms(
            dialState.startMin,
            dialState.durationMin,
            dialState.intervalMin
        )
    }

    val isPmStart = PolarDialMath.mod1440(alarms.first()) >= 720
    val isRingDrag = dialState.gesture == DialGestureMode.RING_5M
    val isBurstSweep = dialState.gesture == DialGestureMode.BURST_SWEEP

    val hubPulseScale = remember { Animatable(1f) }
    LaunchedEffect(presetPulseKey) {
        if (presetPulseKey > 0) {
            hubPulseScale.snapTo(1f)
            hubPulseScale.animateTo(1.07f, tween(130))
            hubPulseScale.animateTo(
                1f,
                spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    // Expressive damped spring animation when preset/stepper/edit changes start or duration while idle
    val visualStartMin12 = remember {
        Animatable(((PolarDialMath.mod1440(dialState.startMin)) % 720).toFloat())
    }
    val visualDurationMin = remember {
        Animatable(dialState.durationMin.toFloat())
    }

    LaunchedEffect(dialState.startMin, dialState.durationMin, dialState.gesture) {
        val currentMod = ((visualStartMin12.value % 720f) + 720f) % 720f
        val targetMod = (PolarDialMath.mod1440(dialState.startMin) % 720).toFloat()
        var diff = targetMod - currentMod
        if (diff > 360f) diff -= 720f
        if (diff < -360f) diff += 720f
        val targetContinuousStart = visualStartMin12.value + diff
        val targetDuration = dialState.durationMin.toFloat()

        if (dialState.gesture != DialGestureMode.IDLE) {
            visualStartMin12.snapTo(targetContinuousStart)
            visualDurationMin.snapTo(targetDuration)
        } else {
            val springSpec = spring<Float>(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
            launch { visualStartMin12.animateTo(targetContinuousStart, springSpec) }
            launch { visualDurationMin.animateTo(targetDuration, springSpec) }
        }
    }

    val guideAlpha by animateFloatAsState(
        targetValue = if (isBurstSweep) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "guideAlpha"
    )
    val sweepGlowAlpha by animateFloatAsState(
        targetValue = if (isBurstSweep) 0.28f else 0.12f,
        animationSpec = spring(),
        label = "sweepGlowAlpha"
    )

    val dialScale = (dialSize.value / 368f).coerceIn(0.64f, 1.0f)
    val hubSize = (138f * dialScale).dp.coerceAtLeast(if (dialSize >= 265.dp) 122.dp else 110.dp)

    // Hoist theme colors outside Canvas DrawScope for dynamic Light/Dark support
    val colorOnSurfaceVariant = BurstColors.OnSurfaceVariant
    val colorSurfaceHighest = BurstColors.SurfaceHighest
    val colorSurfaceHigh = BurstColors.SurfaceHigh
    val colorOutline = BurstColors.Outline
    val colorPrimary = BurstColors.Primary
    val colorPrimaryContainer = BurstColors.PrimaryContainer
    val colorSecondaryContainer = BurstColors.SecondaryContainer

    val innerCardinalPaint = remember(density, dialScale, colorOnSurfaceVariant) {
        Paint().apply {
            isAntiAlias = true
            color = colorOnSurfaceVariant.copy(alpha = 0.85f).toArgb()
            textSize = with(density) { (11.5f * dialScale).coerceAtLeast(9.5f).sp.toPx() }
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            fontFeatureSettings = "tnum"
        }
    }

    val headLabelPaint = remember(density, dialScale) {
        Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.WHITE
            textSize = with(density) { (9.5f * dialScale).coerceAtLeast(8.5f).sp.toPx() }
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            fontFeatureSettings = "tnum"
        }
    }

    val guideDashEffect = remember {
        PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f)
    }

    Box(
        modifier = modifier.size(dialSize),
        contentAlignment = Alignment.Center
    ) {
        val dialA11yDescription = if (alarms.size > 1) {
            "Alarm dial, ${PolarDialMath.formatTime(alarms.first(), is24Hour)}, ${alarms.size} alarms every ${dialState.intervalMin} minutes"
        } else {
            "Alarm dial, ${PolarDialMath.formatTime(alarms.first(), is24Hour)}, single alarm"
        }

        Canvas(
            modifier = Modifier
                .size(dialSize)
                .semantics {
                    contentDescription = dialA11yDescription
                    customActions = listOf(
                        CustomAccessibilityAction("Earlier by 5 minutes") {
                            onStateChange(dialState.copy(startMin = PolarDialMath.mod1440(dialState.startMin - 5)))
                            true
                        },
                        CustomAccessibilityAction("Later by 5 minutes") {
                            onStateChange(dialState.copy(startMin = PolarDialMath.mod1440(dialState.startMin + 5)))
                            true
                        },
                        CustomAccessibilityAction("Add alarm to burst") {
                            val maxDur = (maxBurstAlarms - 1).coerceAtLeast(0) * dialState.intervalMin
                            val nextDur = (dialState.durationMin + dialState.intervalMin).coerceAtMost(maxDur)
                            onStateChange(dialState.copy(durationMin = nextDur))
                            true
                        },
                        CustomAccessibilityAction("Remove alarm from burst") {
                            val nextDur = (dialState.durationMin - dialState.intervalMin).coerceAtLeast(0)
                            onStateChange(dialState.copy(durationMin = nextDur))
                            true
                        }
                    )
                }
                .pointerInput(dialScale, hubSize) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val ringR = with(density) { (118f * dialScale).dp.toPx() }
                    val trackWidth = with(density) { (23f * dialScale).dp.toPx() }
                    val hubRadiusPx = with(density) { hubSize.toPx() / 2f }
                    val minHitR = hubRadiusPx + with(density) { 4.dp.toPx() }

                    // Generous outward threshold + dwell guard so tangential thumb wobble never triggers burst accidentally
                    val burstEnterR = ringR + trackWidth / 2f + with(density) { (26f * dialScale).dp.toPx() }
                    val burstFastEnterR = burstEnterR + with(density) { (10f * dialScale).dp.toPx() }
                    val burstExitR = ringR + trackWidth / 2f + with(density) { (15f * dialScale).dp.toPx() }
                    val burstDwellMs = 95L

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val dx0 = down.position.x - cx
                        val dy0 = down.position.y - cy
                        val r0 = hypot(dx0, dy0)
                        if (r0 < minHitR) return@awaitEachGesture

                        down.consume()
                        val stateAtDown = currentDialState
                        val angle0 = atan2(dy0.toDouble(), dx0.toDouble())
                        var lastAngle = angle0
                        pointerRadiusPx = r0

                        // Require clearly outside the track to start directly in burst sweep
                        val initialMode = if (r0 > burstFastEnterR) {
                            DialGestureMode.BURST_SWEEP
                        } else {
                            DialGestureMode.RING_5M
                        }

                        var anchorStartMin: Int
                        var cumStartRad = 0.0
                        var anchorDurationMin = stateAtDown.durationMin
                        var cumBurstRad = 0.0
                        var outwardSinceMs = -1L

                        var working = if (initialMode == DialGestureMode.BURST_SWEEP) {
                            anchorStartMin = PolarDialMath.mod1440(stateAtDown.startMin)
                            stateAtDown.copy(gesture = DialGestureMode.BURST_SWEEP)
                        } else {
                            // Grabbing the Start handle drags smoothly from current start;
                            // tapping elsewhere on the ring jumps start time while preserving the burst.
                            val startPos = Offset(
                                cx + cos(minutesTo12hRadians(stateAtDown.startMin)).toFloat() * ringR,
                                cy + sin(minutesTo12hRadians(stateAtDown.startMin)).toFloat() * ringR
                            )
                            val distToStart = hypot(down.position.x - startPos.x, down.position.y - startPos.y)
                            val grabbedStartHandle = distToStart <= with(density) { 30.dp.toPx() }
                            if (grabbedStartHandle) {
                                anchorStartMin = PolarDialMath.mod1440(stateAtDown.startMin)
                                stateAtDown.copy(gesture = DialGestureMode.RING_5M)
                            } else {
                                val halfDayOffset = if (PolarDialMath.mod1440(stateAtDown.startMin) >= 720) 720 else 0
                                val snappedStart = PolarDialMath.mod1440(
                                    halfDayOffset + snap12hTo5Min(radiansTo12hMinutes(angle0))
                                )
                                anchorStartMin = snappedStart
                                stateAtDown.copy(
                                    startMin = snappedStart,
                                    gesture = DialGestureMode.RING_5M
                                )
                            }
                        }

                        var lastAlarmCount = PolarDialMath.computeClusterAlarms(
                            working.startMin,
                            working.durationMin,
                            working.intervalMin
                        ).size
                        currentOnStateChange(working)
                        view.performHapticFeedback(
                            if (initialMode == DialGestureMode.BURST_SWEEP) {
                                HapticFeedbackConstants.LONG_PRESS
                            } else {
                                HapticFeedbackConstants.CLOCK_TICK
                            }
                        )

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

                            val stepRad = PolarDialMath.shortestAngleDelta(lastAngle, angle)
                            lastAngle = angle

                            var mode = working.gesture

                            when (mode) {
                                DialGestureMode.RING_5M -> {
                                    val shouldEnterBurst = when {
                                        r > burstFastEnterR -> true
                                        r > burstEnterR -> {
                                            if (outwardSinceMs < 0L) outwardSinceMs = change.uptimeMillis
                                            (change.uptimeMillis - outwardSinceMs) >= burstDwellMs
                                        }
                                        else -> {
                                            outwardSinceMs = -1L
                                            false
                                        }
                                    }
                                    if (shouldEnterBurst) {
                                        mode = DialGestureMode.BURST_SWEEP
                                        anchorDurationMin = working.durationMin
                                        cumBurstRad = 0.0
                                        outwardSinceMs = -1L
                                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                    } else {
                                        cumStartRad += stepRad
                                        val delta5m = (((cumStartRad / (2.0 * PI)) * 720.0) / 5.0).roundToInt() * 5
                                        val nextStart = PolarDialMath.mod1440(anchorStartMin + delta5m)
                                        if (nextStart != working.startMin) {
                                            working = working.copy(startMin = nextStart)
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                    }
                                }

                                DialGestureMode.BURST_SWEEP -> {
                                    if (r <= burstExitR) {
                                        mode = DialGestureMode.RING_5M
                                        anchorStartMin = working.startMin
                                        cumStartRad = 0.0
                                        anchorDurationMin = 0
                                        outwardSinceMs = -1L
                                        working = working.copy(durationMin = 0)
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    } else {
                                        val safeInterval = working.intervalMin.coerceAtLeast(1)
                                        val maxDur = (currentMaxBurstAlarms - 1).coerceAtLeast(0) * safeInterval
                                        val minCumRad = -(anchorDurationMin / 720.0) * (2.0 * PI)
                                        val maxCumRad = ((maxDur - anchorDurationMin) / 720.0) * (2.0 * PI)
                                        cumBurstRad = (cumBurstRad + stepRad).coerceIn(minCumRad, maxCumRad)

                                        val rawDur = anchorDurationMin + (cumBurstRad / (2.0 * PI)) * 720.0
                                        val snappedDur = ((rawDur / safeInterval).roundToInt() * safeInterval)
                                            .coerceIn(0, maxDur)
                                        val newCount = PolarDialMath.computeClusterAlarms(
                                            working.startMin,
                                            snappedDur,
                                            safeInterval
                                        ).size
                                        if (snappedDur != working.durationMin || newCount != lastAlarmCount) {
                                            lastAlarmCount = newCount
                                            working = working.copy(durationMin = snappedDur)
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                    }
                                }

                                else -> {}
                            }

                            working = working.copy(gesture = mode)
                            currentOnStateChange(working)
                        }

                        // Gesture ended
                        currentOnStateChange(working.copy(gesture = DialGestureMode.IDLE))
                    }
                }
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val center = Offset(cx, cy)

            val ringR = (118f * dialScale).dp.toPx()
            val trackWidth = (23f * dialScale).dp.toPx()
            val hubRadiusPx = hubSize.toPx() / 2f
            val burstGuideR = ringR + trackWidth / 2f + (32f * dialScale).dp.toPx()
            val outerMaxR = (174f * dialScale).dp.toPx()

            // 1. Subtle Outer Burst Guide Ring (faint cue at rest; brightens cleanly when pulled outward)
            drawCircle(
                color = colorPrimaryContainer.copy(alpha = 0.12f + 0.30f * guideAlpha),
                radius = burstGuideR,
                center = center,
                style = Stroke(
                    width = if (isBurstSweep) 2.dp.toPx() else 1.dp.toPx(),
                    pathEffect = guideDashEffect
                )
            )

            // 2. 60-Tick Chronograph Graduation Bezel just outside the track
            val tickStartR = ringR + trackWidth / 2f + (3.5f * dialScale).dp.toPx()
            for (m in 0 until 60) {
                val ang = (m.toDouble() / 60.0) * (2.0 * PI) - (PI / 2.0)
                val cosA = cos(ang).toFloat()
                val sinA = sin(ang).toFloat()
                val isCardinal = m % 15 == 0
                val isHour = m % 5 == 0

                val tickLen = when {
                    isCardinal -> 7.5.dp.toPx()
                    isHour -> 5.dp.toPx()
                    else -> 2.5.dp.toPx()
                } * dialScale
                val strokeW = when {
                    isCardinal -> 2.1.dp.toPx()
                    isHour -> 1.4.dp.toPx()
                    else -> 0.85.dp.toPx()
                }
                val tickAlpha = when {
                    isCardinal -> 0.72f
                    isHour -> 0.45f
                    else -> 0.22f
                }
                drawLine(
                    color = colorOnSurfaceVariant.copy(alpha = tickAlpha),
                    start = Offset(cx + cosA * tickStartR, cy + sinA * tickStartR),
                    end = Offset(cx + cosA * (tickStartR + tickLen), cy + sinA * (tickStartR + tickLen)),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }

            // 3. Single Wide Matte-Recessed 12-Hour Track
            drawCircle(
                color = colorSurfaceHighest,
                radius = ringR,
                center = center,
                style = Stroke(width = trackWidth)
            )
            drawCircle(
                color = colorSurfaceHigh,
                radius = ringR,
                center = center,
                style = Stroke(width = (trackWidth - 3.dp.toPx()).coerceAtLeast(8.dp.toPx()))
            )
            drawCircle(
                color = colorOutline.copy(alpha = 0.24f),
                radius = ringR + trackWidth / 2f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = colorOutline.copy(alpha = 0.20f),
                radius = ringR - trackWidth / 2f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // 4. Inner Bezel Cardinal Numerals
            val numeralR = (ringR - trackWidth / 2f - (13f * dialScale).dp.toPx())
                .coerceAtLeast(hubRadiusPx + (10.5f * dialScale).dp.toPx())
            val numeralBaselineOffset = -(innerCardinalPaint.ascent() + innerCardinalPaint.descent()) / 2f
            for (h in listOf(0, 3, 6, 9)) {
                val ang = minutesTo12hRadians(h * 60)
                val cosA = cos(ang).toFloat()
                val sinA = sin(ang).toFloat()
                val label = if (is24Hour) {
                    if (isPmStart) (h + 12).toString() else if (h == 0) "00" else h.toString()
                } else {
                    if (h == 0) "12" else h.toString()
                }
                drawContext.canvas.nativeCanvas.drawText(
                    label,
                    cx + cosA * numeralR,
                    cy + sinA * numeralR + numeralBaselineOffset,
                    innerCardinalPaint
                )
            }

            // 5. Active Burst Arc & Discrete Embedded Pips
            val animStartMod = ((visualStartMin12.value % 720f) + 720f) % 720f
            val animDurMin = visualDurationMin.value.coerceAtLeast(0f)
            val startAngRad = (animStartMod.toDouble() / 720.0) * (2.0 * PI) - (PI / 2.0)
            val startDeg = (animStartMod / 720f) * 360f - 90f
            val sweepDeg = (animDurMin / 720f) * 360f
            val endAngRad = startAngRad + (animDurMin.toDouble() / 720.0) * (2.0 * PI)

            val arcStroke = (trackWidth - 4.dp.toPx()).coerceAtLeast(10.dp.toPx())
            val activeTopLeft = Offset(cx - ringR, cy - ringR)
            val activeSize = Size(ringR * 2f, ringR * 2f)

            val burstBrush = Brush.linearGradient(
                colors = listOf(colorSecondaryContainer, colorPrimary),
                start = Offset(cx - ringR, cy - ringR),
                end = Offset(cx + ringR, cy + ringR)
            )

            if (animDurMin > 0.5f) {
                drawArc(
                    color = colorPrimary.copy(alpha = sweepGlowAlpha),
                    startAngle = startDeg,
                    sweepAngle = sweepDeg.coerceAtLeast(2f),
                    useCenter = false,
                    topLeft = activeTopLeft,
                    size = activeSize,
                    style = Stroke(width = arcStroke + 8.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = burstBrush,
                    startAngle = startDeg,
                    sweepAngle = sweepDeg.coerceAtLeast(2f),
                    useCenter = false,
                    topLeft = activeTopLeft,
                    size = activeSize,
                    style = Stroke(width = arcStroke, cap = StrokeCap.Round)
                )

                // Discrete burst pips inside the track (final pip highlighted in Dawn Amber)
                val stepInt = dialState.intervalMin.coerceAtLeast(1)
                var stepMin = stepInt
                while (stepMin <= animDurMin + 0.5f) {
                    val isLastPip = stepMin + stepInt > animDurMin + 0.5f
                    val pipAng = startAngRad + (stepMin.toDouble() / 720.0) * (2.0 * PI)
                    val pipPos = Offset(cx + cos(pipAng).toFloat() * ringR, cy + sin(pipAng).toFloat() * ringR)
                    val pipR = (if (isLastPip) 4.6f else 3f) * dialScale
                    drawCircle(
                        color = if (isLastPip) colorSecondaryContainer else Color.White,
                        radius = pipR.dp.toPx(),
                        center = pipPos
                    )
                    drawCircle(
                        color = colorPrimary,
                        radius = pipR.dp.toPx(),
                        center = pipPos,
                        style = Stroke(width = if (isLastPip) 1.6.dp.toPx() else 1.2.dp.toPx())
                    )
                    stepMin += stepInt
                }
            }

            // 6. Start Handle (clean Vermilion knob on the ring — zero overlap!)
            val startPos = Offset(cx + cos(startAngRad).toFloat() * ringR, cy + sin(startAngRad).toFloat() * ringR)
            val startR = ((if (isRingDrag) 13.5f else 12f) * dialScale).dp.toPx()
            if (isRingDrag) {
                drawCircle(
                    color = colorPrimary.copy(alpha = 0.22f),
                    radius = startR + 5.dp.toPx(),
                    center = startPos
                )
            }
            drawCircle(
                color = Color(0x2B000000),
                radius = startR + 1.5.dp.toPx(),
                center = Offset(startPos.x, startPos.y + 1.5.dp.toPx())
            )
            drawCircle(color = colorPrimary, radius = startR, center = startPos)
            drawCircle(
                color = Color.White,
                radius = startR,
                center = startPos,
                style = Stroke(width = 2.6.dp.toPx())
            )
            drawCircle(
                color = Color.White,
                radius = (2.8f * dialScale).dp.toPx(),
                center = startPos
            )

            // 7. Outward Pull Burst Sweep Handle (appears cleanly outside the track while pulling out)
            if (isBurstSweep) {
                val cosE = cos(endAngRad).toFloat()
                val sinE = sin(endAngRad).toFloat()
                val headR = pointerRadiusPx.coerceIn(burstGuideR - 4.dp.toPx(), outerMaxR)

                drawLine(
                    color = colorPrimary,
                    start = Offset(
                        cx + cosE * (ringR + trackWidth / 2f + 2.dp.toPx()),
                        cy + sinE * (ringR + trackWidth / 2f + 2.dp.toPx())
                    ),
                    end = Offset(cx + cosE * headR, cy + sinE * headR),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                val headCenter = Offset(cx + cosE * headR, cy + sinE * headR)
                val badgeR = (12f * dialScale).dp.toPx()
                drawCircle(
                    color = Color(0x24000000),
                    radius = badgeR + 1.5.dp.toPx(),
                    center = Offset(headCenter.x, headCenter.y + 1.5.dp.toPx())
                )
                drawCircle(color = colorPrimary, radius = badgeR, center = headCenter)
                drawCircle(
                    color = Color.White,
                    radius = badgeR,
                    center = headCenter,
                    style = Stroke(width = 2.2.dp.toPx())
                )
                val headBaseline = -(headLabelPaint.ascent() + headLabelPaint.descent()) / 2f
                drawContext.canvas.nativeCanvas.drawText(
                    "${alarms.size}×",
                    headCenter.x,
                    headCenter.y + headBaseline,
                    headLabelPaint
                )
            }
        }

        // Center Hub: Dedicated Circular Set / Update CTA
        val noFontPad = remember { PlatformTextStyle(includeFontPadding = false) }
        val isConfirmedSuccess = armConfirmationText != null && !armFeedbackIsWarning
        val setBg by animateColorAsState(
            targetValue = when {
                armConfirmationText == null -> BurstColors.Primary
                armFeedbackIsWarning -> BurstColors.SurfaceHigh
                else -> BurstColors.EmeraldTint
            },
            animationSpec = tween(200),
            label = "hubSetBg"
        )
        val setFg by animateColorAsState(
            targetValue = when {
                armConfirmationText == null -> BurstColors.OnPrimary
                armFeedbackIsWarning -> BurstColors.OnSurface
                else -> BurstColors.EmeraldInk
            },
            animationSpec = tween(200),
            label = "hubSetFg"
        )
        val setBorderColor by animateColorAsState(
            targetValue = if (isConfirmedSuccess) BurstColors.EmeraldBorder else Color.Transparent,
            animationSpec = tween(200),
            label = "hubSetBorder"
        )
        val setLabel = when {
            armConfirmationText == null -> if (isEditing) "Update" else "Set"
            armFeedbackIsWarning -> "Armed"
            armConfirmationText == "Updated" -> "Updated!"
            else -> "Set!"
        }
        val setSubLabel = if (armConfirmationText == null) {
            if (alarms.size > 1) "${alarms.size} alarms" else "1 alarm"
        } else {
            null
        }
        val hubShadowColor = BurstColors.OnSurface.copy(alpha = 0.14f)
        val ctaShadowColor = BurstColors.Primary.copy(alpha = 0.24f)

        Box(
            modifier = Modifier
                .size(hubSize)
                .graphicsLayer {
                    scaleX = hubPulseScale.value
                    scaleY = hubPulseScale.value
                }
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = hubShadowColor,
                    spotColor = hubShadowColor
                )
                .clip(CircleShape)
                .background(BurstColors.SurfaceLowest)
                .border(1.2.dp, BurstColors.SurfaceHighest, CircleShape)
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(
                        elevation = if (armConfirmationText == null) 4.dp else 0.dp,
                        shape = CircleShape,
                        ambientColor = ctaShadowColor,
                        spotColor = ctaShadowColor
                    )
                    .clip(CircleShape)
                    .background(setBg)
                    .then(
                        if (isConfirmedSuccess) {
                            Modifier.border(1.5.dp, setBorderColor, CircleShape)
                        } else {
                            Modifier
                        }
                    )
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (isEditing) "Update alarm" else "Set alarm"
                    ) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                        } else {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        }
                        onArmDial()
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = when {
                        armConfirmationText == null -> Icons.Rounded.AlarmOn
                        armFeedbackIsWarning -> Icons.Rounded.Info
                        else -> Icons.Rounded.Check
                    },
                    contentDescription = null,
                    tint = setFg,
                    modifier = Modifier.size(if (hubSize >= 122.dp) 22.dp else 19.dp)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = setLabel,
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (hubSize >= 122.dp) 15.sp else 13.5.sp,
                        lineHeight = 17.sp,
                        fontFeatureSettings = "tnum",
                        platformStyle = noFontPad
                    ),
                    maxLines = 1,
                    softWrap = false,
                    color = setFg
                )
                if (setSubLabel != null) {
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = setSubLabel,
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.5.sp,
                            lineHeight = 12.sp,
                            fontFeatureSettings = "tnum",
                            platformStyle = noFontPad
                        ),
                        maxLines = 1,
                        softWrap = false,
                        color = setFg.copy(alpha = 0.86f)
                    )
                }
            }
        }
    }
}

private fun minutesTo12hRadians(minutes: Int): Double {
    val m12 = PolarDialMath.mod1440(minutes) % 720
    return (m12.toDouble() / 720.0) * (2.0 * PI) - (PI / 2.0)
}

private fun radiansTo12hMinutes(radians: Double): Double {
    var a = radians + (PI / 2.0)
    val twoPi = 2.0 * PI
    while (a < 0.0) a += twoPi
    while (a >= twoPi) a -= twoPi
    return (a / twoPi) * 720.0
}

private fun snap12hTo5Min(raw12Min: Double): Int {
    val snapped = ((raw12Min / 5.0).roundToInt() * 5) % 720
    return if (snapped < 0) snapped + 720 else snapped
}
