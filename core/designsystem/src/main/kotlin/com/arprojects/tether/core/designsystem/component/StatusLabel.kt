package com.arprojects.tether.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arprojects.tether.core.designsystem.theme.TetherSpacing
import com.arprojects.tether.core.designsystem.theme.TetherTheme

private val MinStatusSize = 12.sp

enum class StatusTone { Neutral, Connected, Error }

/** Titik selalu didampingi teks agar status tidak bergantung pada warna. */
@Composable
fun StatusLabel(text: String, tone: StatusTone, modifier: Modifier = Modifier) {
    val dotColor = when (tone) {
        StatusTone.Neutral -> TetherTheme.colors.textSecondary
        StatusTone.Connected -> TetherTheme.colors.connected
        StatusTone.Error -> TetherTheme.colors.error
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TetherSpacing.lg),
        modifier = modifier,
    ) {
        Box(
            Modifier
                .size(12.dp)
                .background(dotColor, CircleShape),
        )
        // Status terpanjang tidak muat di layar sempit atau font besar dan akan terpotong di tengah kata.
        Text(
            text = text,
            style = TetherTheme.typography.display,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(
                minFontSize = MinStatusSize,
                maxFontSize = TetherTheme.typography.display.fontSize,
            ),
        )
    }
}

@ThemePreviews
@Composable
private fun StatusLabelPreview() {
    PreviewSurface {
        Column(Modifier.padding(TetherSpacing.screen)) {
            StatusLabel(text = "Terputus", tone = StatusTone.Neutral)
            StatusLabel(text = "Tersambung", tone = StatusTone.Connected)
            StatusLabel(text = "Butuh tindakan", tone = StatusTone.Error)
        }
    }
}
