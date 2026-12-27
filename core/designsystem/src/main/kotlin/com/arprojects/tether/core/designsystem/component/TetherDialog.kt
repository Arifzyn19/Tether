package com.arprojects.tether.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Dialog
import com.arprojects.tether.core.designsystem.theme.TetherDimens
import com.arprojects.tether.core.designsystem.theme.TetherShape
import com.arprojects.tether.core.designsystem.theme.TetherSpacing
import com.arprojects.tether.core.designsystem.theme.TetherTheme

/** Tanpa [dismissText], dialog hanya berisi informasi dan punya satu tombol. */
@Composable
fun TetherDialog(
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String?,
    onDismiss: () -> Unit,
    isConfirmEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        DialogSurface(title, confirmText, onConfirm, dismissText, onDismiss, isConfirmEnabled, content)
    }
}

@Composable
private fun DialogSurface(
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String?,
    onDismiss: () -> Unit,
    isConfirmEnabled: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(TetherSpacing.xl),
        modifier = Modifier
            .fillMaxWidth()
            .background(TetherTheme.colors.background, TetherShape)
            .border(TetherDimens.border, TetherTheme.colors.border, TetherShape)
            .padding(TetherSpacing.xl),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(TetherSpacing.md),
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = title,
                style = TetherTheme.typography.title,
                modifier = Modifier.semantics { heading() },
            )
            content()
        }
        Column(verticalArrangement = Arrangement.spacedBy(TetherSpacing.sm)) {
            TetherButton(text = confirmText, onClick = onConfirm, enabled = isConfirmEnabled)
            if (dismissText != null) {
                TetherButton(text = dismissText, onClick = onDismiss, style = TetherButtonStyle.Secondary)
            }
        }
    }
}

@ThemePreviews
@Composable
private fun TetherDialogPreview() {
    PreviewSurface {
        DialogSurface(
            title = "Hapus setelan?",
            confirmText = "Hapus",
            onConfirm = {},
            dismissText = "Batal",
            onDismiss = {},
            isConfirmEnabled = true,
        ) {
            Text("Key di HP ini ikut dihapus.", color = TetherTheme.colors.textSecondary)
        }
    }
}
