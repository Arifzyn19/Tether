package com.arprojects.tether.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.arprojects.tether.core.designsystem.component.CommandField
import com.arprojects.tether.core.designsystem.component.TetherDialog
import com.arprojects.tether.core.designsystem.component.TetherListRow
import com.arprojects.tether.core.designsystem.component.TetherTextField
import com.arprojects.tether.core.designsystem.component.TetherTopBar
import com.arprojects.tether.core.designsystem.component.ThemePreviews
import com.arprojects.tether.core.designsystem.theme.TetherTheme

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(TetherTheme.colors.background)
            .safeDrawingPadding(),
    ) {
        TetherTopBar(title = stringResource(R.string.settings_title), onBack = onBack)
        Column(Modifier.verticalScroll(rememberScrollState())) {
            TetherListRow(
                title = stringResource(R.string.settings_vps),
                supportingText = state.vps?.address ?: stringResource(R.string.settings_vps_empty),
                supportingStyle = if (state.vps == null) {
                    TetherTheme.typography.caption
                } else {
                    TetherTheme.typography.monoCaption
                },
                onClick = { onEvent(SettingsEvent.OpenVps) },
            )
            if (state.vps != null) {
                TetherListRow(
                    title = stringResource(R.string.settings_remote_port),
                    supportingText = state.vps.remotePort.toString(),
                    supportingStyle = TetherTheme.typography.monoCaption,
                    onClick = { onEvent(SettingsEvent.OpenDialog(SettingsDialog.RemotePort())) },
                )
                TetherListRow(
                    title = stringResource(R.string.settings_reset),
                    supportingText = stringResource(R.string.settings_reset_summary),
                    onClick = { onEvent(SettingsEvent.OpenDialog(SettingsDialog.Reset)) },
                )
            }
        }
    }
    if (state.vps != null) {
        when (state.dialog) {
            is SettingsDialog.RemotePort -> RemotePortDialog(state.vps.remotePort, state.dialog.isInvalid, onEvent)
            SettingsDialog.Reset -> ResetDialog(state.vps.removeScript, onEvent)
            null -> Unit
        }
    }
}

@Composable
private fun RemotePortDialog(current: Int, isInvalid: Boolean, onEvent: (SettingsEvent) -> Unit) {
    val port = rememberTextFieldState(current.toString())
    TetherDialog(
        title = stringResource(R.string.settings_remote_port),
        confirmText = stringResource(R.string.settings_remote_port_save),
        onConfirm = { onEvent(SettingsEvent.SaveRemotePort(port.text.toString())) },
        dismissText = stringResource(R.string.settings_cancel),
        onDismiss = { onEvent(SettingsEvent.DismissDialog) },
    ) {
        DialogText(stringResource(R.string.settings_remote_port_body))
        TetherTextField(
            state = port,
            label = stringResource(R.string.settings_remote_port),
            errorText = if (isInvalid) stringResource(R.string.settings_remote_port_error) else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
    }
}

@Composable
private fun ResetDialog(removeScript: String, onEvent: (SettingsEvent) -> Unit) {
    TetherDialog(
        title = stringResource(R.string.settings_reset_title),
        confirmText = stringResource(R.string.settings_reset_confirm),
        onConfirm = { onEvent(SettingsEvent.ConfirmReset) },
        dismissText = stringResource(R.string.settings_cancel),
        onDismiss = { onEvent(SettingsEvent.DismissDialog) },
    ) {
        DialogText(stringResource(R.string.settings_reset_body))
        CommandField(command = removeScript)
    }
}

@Composable
private fun DialogText(text: String) {
    Text(text = text, style = TetherTheme.typography.caption, color = TetherTheme.colors.textSecondary)
}

@ThemePreviews
@Composable
private fun SettingsScreenPreview() {
    TetherTheme {
        SettingsScreen(
            state = SettingsUiState(VpsSummary("tether@203.0.113.7", 15555, removeScript = "")),
            onEvent = {},
            onBack = {},
        )
    }
}
