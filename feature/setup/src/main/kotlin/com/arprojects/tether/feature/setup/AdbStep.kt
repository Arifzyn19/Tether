package com.arprojects.tether.feature.setup

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import com.arprojects.tether.core.connection.PairingState
import com.arprojects.tether.core.connection.messageRes
import com.arprojects.tether.core.designsystem.component.TetherButton
import com.arprojects.tether.core.designsystem.component.TetherButtonStyle
import com.arprojects.tether.core.designsystem.component.TetherTextField
import com.arprojects.tether.core.designsystem.theme.TetherTheme

private const val ADB_STEP = 3

@Composable
internal fun ColumnScope.AdbStep(
    pairing: PairingState,
    onEvent: (SetupEvent) -> Unit,
    onOpenDeveloperOptions: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    when (pairing) {
        PairingState.Idle -> Guide(onEvent, onOpenDeveloperOptions)

        is PairingState.WaitingForCode -> WaitingForCode(pairing, onEvent, onOpenDeveloperOptions)

        PairingState.Working, PairingState.Ready -> StepContent(ADB_STEP, stringResource(R.string.setup_adb_working)) {
            SecondaryText(stringResource(R.string.setup_adb_working_body))
        }

        is PairingState.Failed -> ActivationFailed(pairing, onEvent, onOpenDeveloperOptions)

        PairingState.NotificationsDisabled -> {
            StepContent(ADB_STEP, stringResource(R.string.setup_adb_notifications_title)) {
                SecondaryText(stringResource(R.string.setup_adb_notifications_body))
            }
            StepActions {
                TetherButton(
                    text = stringResource(R.string.setup_adb_notifications_action),
                    onClick = onOpenNotificationSettings,
                )
                TetherButton(
                    text = stringResource(R.string.setup_adb_retry),
                    style = TetherButtonStyle.Secondary,
                    onClick = { onEvent(SetupEvent.StartPairing) },
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.Guide(onEvent: (SetupEvent) -> Unit, onOpenDeveloperOptions: () -> Unit) {
    StepContent(ADB_STEP, stringResource(R.string.setup_adb_title)) {
        Text(stringResource(R.string.setup_adb_guide_wifi))
        Text(stringResource(R.string.setup_adb_guide_developer))
        Text(stringResource(R.string.setup_adb_guide_toggles))
        SecondaryText(stringResource(R.string.setup_adb_guide_why))
    }
    StepActions {
        TetherButton(
            text = stringResource(R.string.setup_adb_start),
            onClick = { onEvent(SetupEvent.StartPairing) },
        )
        TetherButton(
            text = stringResource(R.string.setup_adb_open_options),
            style = TetherButtonStyle.Secondary,
            onClick = onOpenDeveloperOptions,
        )
        TetherButton(
            text = stringResource(R.string.setup_adb_already_paired),
            style = TetherButtonStyle.Secondary,
            onClick = { onEvent(SetupEvent.ActivateAdb(port = "")) },
        )
    }
}

@Composable
private fun ColumnScope.WaitingForCode(
    pairing: PairingState.WaitingForCode,
    onEvent: (SetupEvent) -> Unit,
    onOpenDeveloperOptions: () -> Unit,
) {
    StepContent(ADB_STEP, stringResource(R.string.setup_adb_waiting_title)) {
        Text(stringResource(R.string.setup_adb_waiting_open))
        Text(stringResource(R.string.setup_adb_waiting_reply))
        if (pairing.notice != null) ErrorText(stringResource(pairing.messageRes))
    }
    StepActions {
        TetherButton(text = stringResource(R.string.setup_adb_open_options), onClick = onOpenDeveloperOptions)
        TetherButton(
            text = stringResource(R.string.setup_adb_cancel),
            style = TetherButtonStyle.Secondary,
            onClick = { onEvent(SetupEvent.CancelPairing) },
        )
    }
}

@Composable
private fun ColumnScope.ActivationFailed(
    pairing: PairingState.Failed,
    onEvent: (SetupEvent) -> Unit,
    onOpenDeveloperOptions: () -> Unit,
) {
    val port = rememberTextFieldState()
    StepContent(ADB_STEP, stringResource(R.string.setup_adb_failed_title)) {
        ErrorText(stringResource(pairing.error.messageRes))
        TetherTextField(
            state = port,
            label = stringResource(R.string.setup_adb_port),
            placeholder = stringResource(R.string.setup_adb_port_auto),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        SecondaryText(stringResource(R.string.setup_adb_port_hint))
    }
    StepActions {
        TetherButton(
            text = stringResource(R.string.setup_adb_retry),
            onClick = { onEvent(SetupEvent.ActivateAdb(port.text.toString())) },
        )
        TetherButton(
            text = stringResource(R.string.setup_adb_open_options),
            style = TetherButtonStyle.Secondary,
            onClick = onOpenDeveloperOptions,
        )
        TetherButton(
            text = stringResource(R.string.setup_adb_start),
            style = TetherButtonStyle.Secondary,
            onClick = { onEvent(SetupEvent.StartPairing) },
        )
    }
}

@Composable
private fun ErrorText(text: String) {
    Text(
        text = text,
        color = TetherTheme.colors.error,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
