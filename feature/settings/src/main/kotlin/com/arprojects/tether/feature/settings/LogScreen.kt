package com.arprojects.tether.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arprojects.tether.core.designsystem.component.CopyButton
import com.arprojects.tether.core.designsystem.component.TetherTopBar
import com.arprojects.tether.core.designsystem.component.ThemePreviews
import com.arprojects.tether.core.designsystem.theme.TetherSpacing
import com.arprojects.tether.core.designsystem.theme.TetherTheme

@Composable
fun LogRoute(onBack: () -> Unit, viewModel: LogViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LogScreen(state = state, onBack = onBack)
}

@Composable
internal fun LogScreen(state: LogUiState, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxSize()
            .background(TetherTheme.colors.background)
            .safeDrawingPadding(),
    ) {
        TetherTopBar(title = stringResource(R.string.settings_log), onBack = onBack) {
            if (!state.lines.isNullOrEmpty()) CopyButton(text = state.text)
        }
        val lines = state.lines ?: return@Column
        if (lines.isEmpty()) {
            Text(
                text = stringResource(R.string.log_empty),
                color = TetherTheme.colors.textSecondary,
                modifier = Modifier.padding(horizontal = TetherSpacing.screen, vertical = TetherSpacing.lg),
            )
            return@Column
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(TetherSpacing.lg),
            contentPadding = PaddingValues(horizontal = TetherSpacing.screen, vertical = TetherSpacing.lg),
        ) {
            items(lines) { line ->
                Column(Modifier.semantics(mergeDescendants = true) {}) {
                    Text(
                        text = line.time,
                        style = TetherTheme.typography.monoCaption,
                        color = TetherTheme.colors.textSecondary,
                    )
                    Text(text = line.message, style = TetherTheme.typography.monoCaption)
                }
            }
        }
    }
}

@ThemePreviews
@Composable
private fun LogScreenPreview() {
    TetherTheme {
        LogScreen(
            state = LogUiState(
                listOf(
                    LogLine("27/12 06:12:40", "Tersambung"),
                    LogLine("27/12 06:12:31", "Menyambung ulang: Koneksi ke VPS terputus."),
                    LogLine("26/12 22:01:07", "Tersambung"),
                ),
            ),
            onBack = {},
        )
    }
}
