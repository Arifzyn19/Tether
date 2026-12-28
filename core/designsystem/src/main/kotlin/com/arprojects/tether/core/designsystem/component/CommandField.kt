package com.arprojects.tether.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.arprojects.tether.core.designsystem.theme.TetherDimens
import com.arprojects.tether.core.designsystem.theme.TetherShape
import com.arprojects.tether.core.designsystem.theme.TetherSpacing
import com.arprojects.tether.core.designsystem.theme.TetherTheme

@Composable
fun CommandField(command: String, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .background(TetherTheme.colors.surface, TetherShape)
            .border(TetherDimens.border, TetherTheme.colors.border, TetherShape)
            .padding(start = TetherSpacing.lg, end = TetherSpacing.xs)
            .padding(vertical = TetherSpacing.xs),
    ) {
        Text(
            text = command,
            style = TetherTheme.typography.monoCaption,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = TetherSpacing.sm),
        )
        // Di skrip panjang, tombol yang ikut ke tengah akan berada di luar layar.
        CopyButton(text = command, modifier = Modifier.align(Alignment.Top))
    }
}

@ThemePreviews
@Composable
private fun CommandFieldPreview() {
    PreviewSurface {
        CommandField(
            command = "adb connect 127.0.0.1:15555",
            modifier = Modifier.padding(TetherSpacing.screen),
        )
    }
}
