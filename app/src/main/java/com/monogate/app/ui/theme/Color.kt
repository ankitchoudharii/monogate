package com.monogate.app.ui.theme

import androidx.compose.ui.graphics.Color

data class MonoPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfacePressed: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val scrim: Color
)

val DarkMonoPalette = MonoPalette(
    isDark = true,
    background = Color(0xFF000000),
    surface = Color(0xFF0B0B0B),
    surfaceElevated = Color(0xFF151515),
    surfacePressed = Color(0xFF202020),
    border = Color(0xFF262626),
    borderStrong = Color(0xFF4A4A4A),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFA0A0A0),
    textMuted = Color(0xFF666666),
    accent = Color(0xFFFFFFFF),
    onAccent = Color(0xFF000000),
    scrim = Color(0xD8000000)
)

val LightMonoPalette = MonoPalette(
    isDark = false,
    background = Color(0xFFF6F6F3),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFECECE8),
    surfacePressed = Color(0xFFE0E0DB),
    border = Color(0xFFDADAD4),
    borderStrong = Color(0xFF9C9C96),
    textPrimary = Color(0xFF0A0A0A),
    textSecondary = Color(0xFF575753),
    textMuted = Color(0xFF8A8A84),
    accent = Color(0xFF0A0A0A),
    onAccent = Color(0xFFFFFFFF),
    scrim = Color(0xC2000000)
)
