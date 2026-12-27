package com.arprojects.tether.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

object TetherTheme {
    val colors: TetherColors
        @Composable @ReadOnlyComposable
        get() = LocalTetherColors.current

    val typography: TetherTypography = DefaultTetherTypography
}

@Composable
fun TetherTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkTetherColors else LightTetherColors
    MaterialTheme(colorScheme = colors.toMaterialColorScheme(darkTheme)) {
        CompositionLocalProvider(
            LocalTetherColors provides colors,
            LocalContentColor provides colors.textPrimary,
            LocalTextStyle provides TetherTheme.typography.body,
            LocalTextSelectionColors provides TextSelectionColors(
                handleColor = colors.textPrimary,
                backgroundColor = colors.textPrimary.copy(alpha = 0.25f),
            ),
            content = content,
        )
    }
}

// Komponen Material yang dipakai langsung (misalnya dialog) tetap harus monokrom.
private fun TetherColors.toMaterialColorScheme(darkTheme: Boolean): ColorScheme {
    val base = if (darkTheme) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = action,
        onPrimary = onAction,
        primaryContainer = surface,
        onPrimaryContainer = textPrimary,
        secondary = textSecondary,
        onSecondary = background,
        secondaryContainer = surface,
        onSecondaryContainer = textPrimary,
        tertiary = textSecondary,
        onTertiary = background,
        tertiaryContainer = surface,
        onTertiaryContainer = textPrimary,
        background = background,
        onBackground = textPrimary,
        surface = background,
        onSurface = textPrimary,
        surfaceVariant = surface,
        onSurfaceVariant = textSecondary,
        surfaceTint = background,
        surfaceContainerLowest = background,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surface,
        surfaceContainerHighest = surface,
        error = error,
        onError = background,
        outline = border,
        outlineVariant = border,
    )
}
