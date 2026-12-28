package com.arprojects.tether.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arprojects.tether.core.designsystem.theme.TetherSpacing

/** Tinggi layar, dalam ukuran font normal, yang masih menyisakan ruang baca di atas tombol yang menempel. */
private val MinHeightForPinnedActions = 320.dp

/**
 * Isi yang bisa digulir dengan tombol menempel di bawah. Di layar pendek atau font besar tombolnya ikut tergulir,
 * karena jika tetap menempel isinya bisa tertutup seluruhnya.
 */
@Composable
fun TetherActionLayout(
    actions: (@Composable ColumnScope.() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val isPinned = maxHeight / LocalDensity.current.fontScale >= MinHeightForPinnedActions
        val viewportHeight = maxHeight
        Column(if (isPinned) Modifier else Modifier.verticalScroll(rememberScrollState())) {
            Column(
                verticalArrangement = if (isPinned) Arrangement.Top else Arrangement.SpaceBetween,
                modifier = if (isPinned) Modifier else Modifier.heightIn(min = viewportHeight),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(TetherSpacing.xl),
                    modifier = (if (isPinned) Modifier.weight(1f).verticalScroll(rememberScrollState()) else Modifier)
                        .padding(horizontal = TetherSpacing.screen, vertical = TetherSpacing.lg),
                    content = content,
                )
                if (actions != null) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(TetherSpacing.md),
                        modifier = Modifier.padding(TetherSpacing.screen),
                        content = actions,
                    )
                }
            }
        }
    }
}

@ThemePreviews
@Preview(name = "Layar pendek, font besar", heightDp = 400, fontScale = 2f)
@Composable
private fun TetherActionLayoutPreview() {
    PreviewSurface {
        TetherActionLayout(actions = { TetherButton(text = "Lanjut", onClick = {}) }) {
            Text("Sambungkan HP ke WiFi, lalu buka opsi pengembang.")
        }
    }
}
