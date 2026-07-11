package com.groundcontrol.tuner.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.random.Random

@Composable
fun StarfieldBackground(modifier: Modifier = Modifier) {
    val stars = remember {
        List(120) {
            Star(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                radius = Random.nextFloat() * 2f + 0.5f,
                alpha = Random.nextFloat() * 0.7f + 0.3f,
                tint = when (Random.nextInt(4)) {
                    0 -> SpaceColors.NeonCyan
                    1 -> SpaceColors.StarWhite
                    2 -> SpaceColors.SolarGold
                    else -> SpaceColors.PlasmaPink
                },
            )
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        stars.forEach { star ->
            drawCircle(
                color = star.tint.copy(alpha = star.alpha),
                radius = star.radius,
                center = Offset(star.x * size.width, star.y * size.height),
            )
        }
    }
}

private data class Star(
    val x: Float,
    val y: Float,
    val radius: Float,
    val alpha: Float,
    val tint: Color,
)