package com.arprojects.tether.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.arprojects.tether.core.designsystem.theme.DarkTetherColors
import com.arprojects.tether.core.designsystem.theme.LightTetherColors
import com.arprojects.tether.core.designsystem.theme.TetherColors
import org.junit.Assert.assertTrue
import org.junit.Test

private const val WCAG_AA_TEXT = 4.5f
private const val WCAG_AA_NON_TEXT = 3f

class ColorContrastTest {

    @Test
    fun `warna gelap memenuhi WCAG AA`() = assertReadable(DarkTetherColors)

    @Test
    fun `warna terang memenuhi WCAG AA`() = assertReadable(LightTetherColors)

    private fun assertReadable(colors: TetherColors) {
        for (container in listOf(colors.background, colors.surface)) {
            assertContrast(colors.textPrimary, container, WCAG_AA_TEXT)
            assertContrast(colors.textSecondary, container, WCAG_AA_TEXT)
            assertContrast(colors.error, container, WCAG_AA_TEXT)
        }
        assertContrast(colors.onAction, colors.action, WCAG_AA_TEXT)
        assertContrast(colors.connected, colors.background, WCAG_AA_NON_TEXT)
    }

    private fun assertContrast(foreground: Color, background: Color, minimum: Float) {
        val lighter = maxOf(foreground.luminance(), background.luminance())
        val darker = minOf(foreground.luminance(), background.luminance())
        val ratio = (lighter + 0.05f) / (darker + 0.05f)
        assertTrue("$foreground di atas $background hanya $ratio", ratio >= minimum)
    }
}
