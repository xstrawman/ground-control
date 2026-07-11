package com.groundcontrol.tuner.ui

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

object SpaceColors {
    val DeepSpace = Color(0xFF050510)
    val NebulaPurple = Color(0xFF2D1B69)
    val CosmicBlue = Color(0xFF0A2463)
    val StarWhite = Color(0xFFE8E8FF)
    val NeonCyan = Color(0xFF00F5FF)
    val PlasmaPink = Color(0xFFFF2E97)
    val SolarGold = Color(0xFFFFD700)
    val AuroraGreen = Color(0xFF39FF14)
    val MeteorOrange = Color(0xFFFF6B35)
    val VoidGray = Color(0xFF4A4A6A)
    val PanelDark = Color(0xFF12122A)
    val PanelBorder = Color(0xFF3D3D8C)
    val InTune = Color(0xFF00FF88)
    val Sharp = Color(0xFFFF3366)
    val Flat = Color(0xFFCC66FF)
}

val SpaceBackground = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF0B0033),
        Color(0xFF150A40),
        Color(0xFF050510),
        Color(0xFF000008),
    ),
)

val NebulaGlow = Brush.radialGradient(
    colors = listOf(
        Color(0x55331177),
        Color(0x220A2463),
        Color.Transparent,
    ),
)