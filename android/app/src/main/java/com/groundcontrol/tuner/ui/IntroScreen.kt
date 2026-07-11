package com.groundcontrol.tuner.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun IntroScreen(onFinished: () -> Unit) {
    val sprayProgress = remember { Animatable(0f) }
    val astronautBob = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(300)
        sprayProgress.animateTo(1f, tween(2800, easing = FastOutSlowInEasing))
        delay(1000)
        onFinished()
    }

    LaunchedEffect(Unit) {
        while (true) {
            astronautBob.animateTo(8f, tween(900, easing = FastOutSlowInEasing))
            astronautBob.animateTo(-8f, tween(900, easing = FastOutSlowInEasing))
        }
    }

    val infinite = rememberInfiniteTransition(label = "punkPulse")
    val punkFlash by infinite.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
        label = "flash",
    )

    val sprayParticles = remember {
        List(80) {
            SprayParticle(
                x = 0.18f + Random.nextFloat() * 0.64f,
                y = 0.28f + Random.nextFloat() * 0.22f,
                radius = Random.nextFloat() * 6f + 2f,
                color = when (Random.nextInt(4)) {
                    0 -> Color(0xFFFF2E97)
                    1 -> Color(0xFF00F5FF)
                    2 -> Color(0xFFFFD700)
                    else -> Color(0xFF39FF14)
                },
                delay = Random.nextFloat() * 0.7f,
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1A0533), Color(0xFF050510), Color(0xFF000008)),
                ),
            )
            .clickable { onFinished() },
    ) {
        StarfieldBackground()

        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Brick wall / space station panel
            drawRect(
                brush = Brush.linearGradient(
                    listOf(Color(0xFF2A2A3A), Color(0xFF1A1A28), Color(0xFF2A2A3A)),
                    start = Offset(0f, h * 0.55f),
                    end = Offset(w, h * 0.9f),
                ),
                topLeft = Offset(0f, h * 0.52f),
                size = Size(w, h * 0.48f),
            )

            // Punk stickers
            drawCircle(Color(0xFFFF2E97), radius = 18f, center = Offset(w * 0.12f, h * 0.58f))
            drawCircle(Color(0xFF00F5FF), radius = 12f, center = Offset(w * 0.88f, h * 0.62f))

            // Astronaut 1 (left) — spray painting
            rotate(-8f, pivot = Offset(w * 0.28f, h * 0.48f + astronautBob.value)) {
                drawPunkAstronaut(
                    center = Offset(w * 0.28f, h * 0.48f + astronautBob.value),
                    scale = 1.1f,
                    suitColor = Color(0xFFE8E8FF),
                    accent = SpaceColors.PlasmaPink,
                    mohawk = true,
                )
                if (sprayProgress.value > 0.1f) {
                    drawSprayStream(
                        from = Offset(w * 0.36f, h * 0.42f + astronautBob.value),
                        to = Offset(w * 0.5f, h * 0.36f),
                        color = SpaceColors.NeonCyan.copy(alpha = punkFlash),
                    )
                }
            }

            // Astronaut 2 (right) — spray painting the credit tag
            rotate(10f, pivot = Offset(w * 0.72f, h * 0.5f - astronautBob.value)) {
                drawPunkAstronaut(
                    center = Offset(w * 0.72f, h * 0.5f - astronautBob.value),
                    scale = 0.95f,
                    suitColor = Color(0xFFCCCCFF),
                    accent = SpaceColors.SolarGold,
                    mohawk = false,
                )
                if (sprayProgress.value > 0.35f) {
                    drawSprayStream(
                        from = Offset(w * 0.64f, h * 0.44f - astronautBob.value),
                        to = Offset(w * 0.52f, h * 0.54f),
                        color = SpaceColors.PlasmaPink.copy(alpha = punkFlash),
                    )
                }
            }

            // Spray paint particles
            sprayParticles.forEach { p ->
                val t = ((sprayProgress.value - p.delay) / (1f - p.delay)).coerceIn(0f, 1f)
                if (t > 0f) {
                    drawCircle(
                        color = p.color.copy(alpha = t * 0.85f),
                        radius = p.radius * t,
                        center = Offset(p.x * w, p.y * h),
                    )
                }
            }

            // GROUND CONTROL + artist credit graffiti
            val graffitiAlpha = sprayProgress.value.coerceIn(0f, 1f)
            if (graffitiAlpha > 0.05f) {
                drawGraffitiText(
                    text = "GROUND",
                    center = Offset(w * 0.5f, h * 0.26f),
                    progress = graffitiAlpha,
                    primary = SpaceColors.NeonCyan,
                    rotation = -4f,
                    sizePx = 64f,
                )
                drawGraffitiText(
                    text = "CONTROL",
                    center = Offset(w * 0.5f, h * 0.34f),
                    progress = (graffitiAlpha - 0.12f).coerceIn(0f, 1f),
                    primary = SpaceColors.PlasmaPink,
                    rotation = -3f,
                    sizePx = 70f,
                )

                // Artist credit — sprayed by the right astronaut
                drawGraffitiText(
                    text = "By Denver",
                    center = Offset(w * 0.5f, h * 0.44f),
                    progress = (graffitiAlpha - 0.28f).coerceIn(0f, 1f),
                    primary = SpaceColors.SolarGold,
                    rotation = -2f,
                    sizePx = 34f,
                )
                drawGraffitiText(
                    text = "Singer/songwriter",
                    center = Offset(w * 0.5f, h * 0.49f),
                    progress = (graffitiAlpha - 0.38f).coerceIn(0f, 1f),
                    primary = SpaceColors.NeonCyan,
                    rotation = -1.5f,
                    sizePx = 26f,
                )
                drawGraffitiText(
                    text = "L1VE ANiMAl",
                    center = Offset(w * 0.5f, h * 0.56f),
                    progress = (graffitiAlpha - 0.48f).coerceIn(0f, 1f),
                    primary = SpaceColors.PlasmaPink,
                    rotation = -5f,
                    sizePx = 48f,
                )

                // Drips from the tags
                if (graffitiAlpha > 0.55f) {
                    val dripAlpha = ((graffitiAlpha - 0.55f) / 0.45f).coerceIn(0f, 1f)
                    listOf(
                        Triple(0.38f, 0.37f, SpaceColors.PlasmaPink),
                        Triple(0.52f, 0.37f, SpaceColors.NeonCyan),
                        Triple(0.44f, 0.57f, SpaceColors.PlasmaPink),
                        Triple(0.58f, 0.57f, SpaceColors.SolarGold),
                    ).forEach { (dx, dy, color) ->
                        drawLine(
                            color = color.copy(alpha = dripAlpha * 0.8f),
                            start = Offset(w * dx, h * dy),
                            end = Offset(w * dx, h * dy + 36f * dripAlpha),
                            strokeWidth = 4f,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
        }

        Text(
            "TAP TO SKIP",
            color = SpaceColors.StarWhite.copy(alpha = 0.45f),
            fontSize = 11.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp),
        )
    }
}

private data class SprayParticle(
    val x: Float,
    val y: Float,
    val radius: Float,
    val color: Color,
    val delay: Float,
)

private fun DrawScope.drawPunkAstronaut(
    center: Offset,
    scale: Float,
    suitColor: Color,
    accent: Color,
    mohawk: Boolean,
) {
    val s = scale * size.minDimension * 0.0012f

    // Legs
    drawLine(Color(0xFF333355), center + Offset(-14f * s, 40f * s), center + Offset(-8f * s, 75f * s), 8f * s, cap = StrokeCap.Round)
    drawLine(Color(0xFF333355), center + Offset(14f * s, 40f * s), center + Offset(8f * s, 75f * s), 8f * s, cap = StrokeCap.Round)

    // Body
    drawRoundRect(
        color = suitColor,
        topLeft = center + Offset(-28f * s, -5f * s),
        size = Size(56f * s, 50f * s),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(12f * s),
    )
    // Punk patches
    drawCircle(accent, radius = 8f * s, center = center + Offset(-12f * s, 18f * s))
    drawRect(SpaceColors.NeonCyan, topLeft = center + Offset(8f * s, 10f * s), size = Size(16f * s, 6f * s))

    // Arms
    drawLine(suitColor, center + Offset(-28f * s, 8f * s), center + Offset(-50f * s, 28f * s), 10f * s, cap = StrokeCap.Round)
    drawLine(suitColor, center + Offset(28f * s, 8f * s), center + Offset(48f * s, 20f * s), 10f * s, cap = StrokeCap.Round)

    // Spray can
    drawRoundRect(
        color = accent,
        topLeft = center + Offset(42f * s, 8f * s),
        size = Size(14f * s, 28f * s),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f * s),
    )

    // Helmet
    drawCircle(Color(0xFF222244), radius = 30f * s, center = center + Offset(0f, -35f * s))
    drawCircle(Color(0x8800F5FF), radius = 22f * s, center = center + Offset(0f, -35f * s))

    // Face
    drawCircle(Color(0xFFFFCCAA), radius = 14f * s, center = center + Offset(0f, -35f * s))
    drawCircle(Color(0xFF000000), radius = 2.5f * s, center = center + Offset(-6f * s, -37f * s))
    drawCircle(Color(0xFF000000), radius = 2.5f * s, center = center + Offset(6f * s, -37f * s))

    if (mohawk) {
        for (i in -2..2) {
            val angle = i * 18f
            val tip = center + Offset(
                sin(angle * PI / 180).toFloat() * 8f * s,
                -58f * s - kotlin.math.abs(i) * 2f * s,
            )
            drawLine(accent, center + Offset(i * 5f * s, -50f * s), tip, 4f * s, cap = StrokeCap.Round)
        }
    } else {
        // Spiky hair under helmet
        drawLine(SpaceColors.SolarGold, center + Offset(-10f * s, -50f * s), center + Offset(0f, -62f * s), 4f * s)
        drawLine(SpaceColors.SolarGold, center + Offset(10f * s, -50f * s), center + Offset(0f, -62f * s), 4f * s)
    }
}

private fun DrawScope.drawSprayStream(from: Offset, to: Offset, color: Color) {
    val path = Path().apply {
        moveTo(from.x, from.y)
        quadraticBezierTo(
            (from.x + to.x) / 2f + 20f,
            (from.y + to.y) / 2f - 30f,
            to.x,
            to.y,
        )
    }
    drawPath(path, color, style = Stroke(width = 8f, cap = StrokeCap.Round))
    val mist = listOf(-4f, 2f, -2f, 5f, -3f, 1f, -5f)
    for (i in 0..6) {
        val t = i / 6f
        val x = from.x + (to.x - from.x) * t + mist[i]
        val y = from.y + (to.y - from.y) * t + mist[6 - i]
        drawCircle(color.copy(alpha = 0.6f), radius = 4f + i * 1.5f, center = Offset(x, y))
    }
}

private fun DrawScope.drawGraffitiText(
    text: String,
    center: Offset,
    progress: Float,
    primary: Color,
    rotation: Float = -4f,
    sizePx: Float,
) {
    if (progress <= 0f) return

    val strokeWidth = (sizePx * 0.12f).coerceIn(4f, 10f)
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        textAlign = android.graphics.Paint.Align.CENTER
        textSize = sizePx * progress.coerceAtLeast(0.25f)
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT_BOLD, android.graphics.Typeface.BOLD)
        style = android.graphics.Paint.Style.STROKE
        this.strokeWidth = strokeWidth
        color = android.graphics.Color.BLACK
    }
    val fill = android.graphics.Paint(paint).apply {
        style = android.graphics.Paint.Style.FILL
        color = android.graphics.Color.argb(
            (255 * progress).toInt(),
            (primary.red * 255).toInt(),
            (primary.green * 255).toInt(),
            (primary.blue * 255).toInt(),
        )
    }

    drawContext.canvas.nativeCanvas.apply {
        save()
        rotate(rotation, center.x, center.y)
        drawText(text, center.x + 3f, center.y + 3f, paint)
        drawText(text, center.x, center.y, fill)
        restore()
    }
}