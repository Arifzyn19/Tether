package com.arprojects.tether.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class TetherColors(
    val background: Color,
    val surface: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val action: Color,
    val onAction: Color,
    /** Hanya untuk titik status tersambung. */
    val connected: Color,
    /** Hanya untuk error. */
    val error: Color,
)

internal val DarkTetherColors = TetherColors(
    background = Color(0xFF0A0A0A),
    surface = Color(0xFF141414),
    border = Color(0xFF262626),
    textPrimary = Color(0xFFF5F5F5),
    textSecondary = Color(0xFFA0A0A0),
    action = Color.White,
    onAction = Color.Black,
    connected = Color(0xFF3FB970),
    error = Color(0xFFF16A6A),
)

internal val LightTetherColors = TetherColors(
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFF6F6F6),
    border = Color(0xFFE4E4E4),
    textPrimary = Color(0xFF0A0A0A),
    textSecondary = Color(0xFF5F5F5F),
    action = Color.Black,
    onAction = Color.White,
    connected = Color(0xFF1E8A4A),
    error = Color(0xFFC62F2F),
)

internal val LocalTetherColors = staticCompositionLocalOf<TetherColors> {
    error("TetherTheme belum dipasang")
}
