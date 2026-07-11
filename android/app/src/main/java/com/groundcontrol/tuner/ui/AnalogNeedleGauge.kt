package com.groundcontrol.tuner.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun AnalogNeedleGauge(
    cents: Double?,
    hasSignal: Boolean,
    rangeCents: Double,
    inTuneCents: Double,
    zoomAmount: Float,
    isPlucking: Boolean,
    modifier: Modifier = Modifier,
) {
    val clamped = if (hasSignal) {
        (cents ?: 0.0).coerceIn(-rangeCents, rangeCents)
    } else {
        0.0
    }
    val needleAnim = remember { Animatable(0f) }
    val zoomAnim = remember { Animatable(1f) }

    LaunchedEffect(clamped, rangeCents) {
        val normalized = (clamped / rangeCents * 50.0).toFloat()
        needleAnim.animateTo(
            targetValue = normalized,
            animationSpec = spring(
                dampingRatio = if (isPlucking) Spring.DampingRatioNoBouncy else Spring.DampingRatioMediumBouncy,
                stiffness = if (isPlucking) Spring.StiffnessMedium else Spring.StiffnessMediumLow,
            ),
        )
    }

    LaunchedEffect(zoomAmount) {
        val targetScale = 1f + zoomAmount * 0.28f
        zoomAnim.animateTo(
            targetValue = targetScale,
            animationSpec = spring(stiffness = Spring.StiffnessLow),
        )
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(if (isPlucking) 250.dp else 220.dp),
    ) {
        val cx = size.width / 2f
        val cy = size.height * 0.82f
        val baseRadius = size.minDimension * 0.38f

        scale(zoomAnim.value, zoomAnim.value, pivot = Offset(cx, cy)) {
            val radius = baseRadius

            // Precision zoom ring pulse
            if (zoomAmount > 0.2f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SpaceColors.NeonCyan.copy(alpha = 0.35f * zoomAmount),
                            Color.Transparent,
                        ),
                    ),
                    radius = radius + 24f,
                    center = Offset(cx, cy),
                )
            }

            drawArc(
                brush = Brush.sweepGradient(
                    listOf(
                        SpaceColors.PlasmaPink.copy(alpha = 0.6f),
                        SpaceColors.NeonCyan.copy(alpha = 0.6f),
                        SpaceColors.SolarGold.copy(alpha = 0.6f),
                        SpaceColors.PlasmaPink.copy(alpha = 0.6f),
                    ),
                ),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - radius - 8f, cy - radius - 8f),
                size = androidx.compose.ui.geometry.Size((radius + 8f) * 2, (radius + 8f) * 2),
                style = Stroke(width = 3f),
            )

            drawArc(
                color = SpaceColors.PanelBorder,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - radius, cy - radius),
                size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2),
                style = Stroke(width = 6f, cap = StrokeCap.Round),
            )

            val greenStart = mathAngleToCanvas(centsToAngle(inTuneCents, rangeCents))
            val greenEnd = mathAngleToCanvas(centsToAngle(-inTuneCents, rangeCents))
            drawArc(
                color = SpaceColors.InTune.copy(alpha = 0.85f),
                startAngle = greenStart,
                sweepAngle = greenEnd - greenStart,
                useCenter = false,
                topLeft = Offset(cx - radius - 2f, cy - radius - 2f),
                size = androidx.compose.ui.geometry.Size((radius + 2f) * 2, (radius + 2f) * 2),
                style = Stroke(width = if (isPlucking) 14f else 10f, cap = StrokeCap.Round),
            )

            val tickStep = if (rangeCents <= 12.0) 1 else if (rangeCents <= 25.0) 2 else 5
            val maxTick = rangeCents.roundToInt()
            for (tick in -maxTick..maxTick step tickStep) {
                val angle = centsToAngle(tick.toDouble(), rangeCents)
                val major = tick % (tickStep * 5).coerceAtLeast(5) == 0 || tick == 0
                val inner = radius - if (major) 22f else 12f
                val outer = radius + if (major) 6f else 2f
                val color = when {
                    tick == 0 -> SpaceColors.InTune
                    kotlin.math.abs(tick) <= inTuneCents.roundToInt() -> SpaceColors.NeonCyan
                    else -> SpaceColors.VoidGray
                }
                val p1 = polar(cx, cy, inner, angle)
                val p2 = polar(cx, cy, outer, angle)
                drawLine(color, p1, p2, strokeWidth = if (major) 3f else 1.5f, cap = StrokeCap.Round)
            }

            val paint = android.graphics.Paint().apply {
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.CENTER
                textSize = if (isPlucking) 24f else 28f
            }
            drawContext.canvas.nativeCanvas.apply {
                paint.color = android.graphics.Color.parseColor("#CC66FF")
                drawText("◀ FLAT", cx - radius * 0.75f, cy - radius * 0.35f, paint)
                paint.color = android.graphics.Color.parseColor("#FF3366")
                drawText("SHARP ▶", cx + radius * 0.75f, cy - radius * 0.35f, paint)
                paint.color = android.graphics.Color.parseColor("#00FF88")
                paint.textSize = if (isPlucking) 28f else 32f
                val zero = polar(cx, cy, radius + 28f, centsToAngle(0.0, rangeCents))
                drawText("0", zero.x, zero.y + 10f, paint)

                if (isPlucking) {
                    paint.color = android.graphics.Color.parseColor("#00F5FF")
                    paint.textSize = 22f
                    drawText("◉ PRECISION ZOOM", cx, cy - radius - 18f, paint)
                }
            }

            val needleAngle = centsToAngle(needleAnim.value.toDouble(), 50.0)
            val needleColor = when {
                !hasSignal -> SpaceColors.VoidGray
                kotlin.math.abs(needleAnim.value) <= inTuneCents.toFloat() -> SpaceColors.InTune
                needleAnim.value > 0 -> SpaceColors.Sharp
                else -> SpaceColors.Flat
            }
            val tip = polar(cx, cy, radius - 18f, needleAngle)
            val tail = polar(cx, cy, 22f, needleAngle + PI)

            drawLine(
                color = needleColor.copy(alpha = 0.35f),
                start = Offset(cx + 2f, cy + 2f),
                end = Offset(tip.x + 2f, tip.y + 2f),
                strokeWidth = 4f,
                cap = StrokeCap.Round,
            )
            drawLine(needleColor, Offset(cx, cy), tip, strokeWidth = if (isPlucking) 5f else 4f, cap = StrokeCap.Round)
            drawLine(SpaceColors.StarWhite.copy(alpha = 0.5f), Offset(cx, cy), tail, strokeWidth = 3f, cap = StrokeCap.Round)

            drawCircle(SpaceColors.StarWhite, radius = 10f, center = Offset(cx, cy))
            drawCircle(needleColor, radius = 5f, center = Offset(cx, cy))
        }
    }
}

private fun centsToAngle(cents: Double, rangeCents: Double): Double =
    PI / 2.0 - (cents / rangeCents) * (PI / 2.0)

private fun mathAngleToCanvas(radians: Double): Float {
    var deg = (-Math.toDegrees(radians)).toFloat()
    if (deg < 0f) deg += 360f
    return deg
}

private fun polar(cx: Float, cy: Float, r: Float, angle: Double): Offset =
    Offset(
        cx + r * cos(angle).toFloat(),
        cy - r * sin(angle).toFloat(),
    )