package com.arprojects.tether.feature.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.arprojects.tether.core.connection.PairingState
import com.arprojects.tether.core.connection.message
import com.arprojects.tether.core.designsystem.component.CommandField
import com.arprojects.tether.core.designsystem.component.TetherActionLayout
import com.arprojects.tether.core.designsystem.component.TetherButton
import com.arprojects.tether.core.designsystem.component.TetherButtonStyle
import com.arprojects.tether.core.designsystem.component.TetherTextField
import com.arprojects.tether.core.designsystem.component.TetherTopBar
import com.arprojects.tether.core.designsystem.component.ThemePreviews
import com.arprojects.tether.core.designsystem.theme.TetherSpacing
import com.arprojects.tether.core.designsystem.theme.TetherTheme
import com.arprojects.tether.core.model.AdbError
import com.arprojects.tether.core.model.DEFAULT_SSH_PORT
import com.arprojects.tether.core.model.HostKey
import com.arprojects.tether.core.model.TunnelError
import com.arprojects.tether.core.model.VpsConfig
import com.arprojects.tether.core.model.VpsField

private const val STEP_COUNT = 4
private const val INSTALL_ADB_COMMAND = "sudo apt update && sudo apt install -y adb"
private const val HOST_EXAMPLE = "203.0.113.7"
private const val USERNAME_EXAMPLE = "tether"

@Composable
fun SetupScreen(
    state: SetupUiState,
    isUsbDebuggingOn: Boolean,
    onEvent: (SetupEvent) -> Unit,
    onBack: () -> Unit,
    onOpenDeveloperOptions: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(TetherTheme.colors.background)
            .safeDrawingPadding(),
    ) {
        TetherTopBar(title = stringResource(R.string.setup_title), onBack = onBack)
        when (state) {
            SetupUiState.Loading, SetupUiState.Done -> Unit

            is SetupUiState.Form -> FormStep(state, onEvent)

            is SetupUiState.Install -> if (state.test is TestState.ConfirmHostKey) {
                HostKeyStep(state.test, onEvent)
            } else {
                InstallStep(state, onEvent)
            }

            is SetupUiState.Adb -> AdbStep(state.pairing, onEvent, onOpenDeveloperOptions, onOpenNotificationSettings)

            is SetupUiState.Finish -> FinishStep(state, isUsbDebuggingOn, onEvent, onOpenDeveloperOptions)
        }
    }
}

@Composable
private fun FormStep(state: SetupUiState.Form, onEvent: (SetupEvent) -> Unit) {
    val host = rememberTextFieldState(state.initial?.host.orEmpty())
    val sshPort = rememberTextFieldState((state.initial?.sshPort ?: DEFAULT_SSH_PORT).toString())
    val username = rememberTextFieldState(state.initial?.username.orEmpty())

    Step(
        step = 1,
        title = stringResource(R.string.setup_form_title),
        actions = {
            TetherButton(
                text = stringResource(R.string.setup_form_next),
                onClick = {
                    onEvent(
                        SetupEvent.SubmitForm(
                            host = host.text.toString(),
                            sshPort = sshPort.text.toString(),
                            username = username.text.toString(),
                        ),
                    )
                },
            )
        },
    ) {
        TetherTextField(
            state = host,
            label = stringResource(R.string.setup_form_host),
            placeholder = HOST_EXAMPLE,
            errorText = errorText(VpsField.Host in state.invalidFields, R.string.setup_form_host_error),
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Next,
            ),
        )
        TetherTextField(
            state = sshPort,
            label = stringResource(R.string.setup_form_port),
            errorText = errorText(VpsField.SshPort in state.invalidFields, R.string.setup_form_port_error),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        )
        Column(verticalArrangement = Arrangement.spacedBy(TetherSpacing.sm)) {
            TetherTextField(
                state = username,
                label = stringResource(R.string.setup_form_username),
                placeholder = USERNAME_EXAMPLE,
                errorText = errorText(VpsField.Username in state.invalidFields, R.string.setup_form_username_error),
                keyboardOptions = KeyboardOptions(
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done,
                ),
            )
            SecondaryText(stringResource(R.string.setup_form_username_hint))
        }
    }
}

@Composable
private fun InstallStep(state: SetupUiState.Install, onEvent: (SetupEvent) -> Unit) {
    Step(
        step = 2,
        title = stringResource(R.string.setup_install_title),
        actions = {
            if (state.test is TestState.Failed) {
                Text(
                    text = state.test.error.testMessage(),
                    style = TetherTheme.typography.caption,
                    color = TetherTheme.colors.error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            val isRunning = state.test == TestState.Running
            TetherButton(
                text = stringResource(if (isRunning) R.string.setup_install_testing else R.string.setup_install_test),
                enabled = !isRunning,
                onClick = { onEvent(SetupEvent.Test) },
            )
        },
    ) {
        SecondaryText(stringResource(R.string.setup_install_body, state.username, state.remotePort.toString()))
        CommandField(command = state.script)
    }
}

@Composable
private fun FinishStep(
    state: SetupUiState.Finish,
    isUsbDebuggingOn: Boolean,
    onEvent: (SetupEvent) -> Unit,
    onOpenDeveloperOptions: () -> Unit,
) {
    Step(
        step = 4,
        title = stringResource(R.string.setup_finish_title),
        actions = {
            TetherButton(text = stringResource(R.string.setup_finish_action), onClick = { onEvent(SetupEvent.Connect) })
            if (!isUsbDebuggingOn) {
                TetherButton(
                    text = stringResource(R.string.setup_adb_open_options),
                    style = TetherButtonStyle.Secondary,
                    onClick = onOpenDeveloperOptions,
                )
            }
        },
    ) {
        if (!isUsbDebuggingOn) {
            Text(text = stringResource(R.string.setup_finish_usb_off), color = TetherTheme.colors.error)
        }
        SecondaryText(stringResource(R.string.setup_finish_wifi))
        Labeled(stringResource(R.string.setup_finish_install)) { CommandField(command = INSTALL_ADB_COMMAND) }
        Labeled(stringResource(R.string.setup_finish_connect)) { CommandField(command = state.adbCommand) }
        SecondaryText(stringResource(R.string.setup_finish_approve))
    }
}

@Composable
private fun HostKeyStep(test: TestState.ConfirmHostKey, onEvent: (SetupEvent) -> Unit) {
    val isChanged = test.previous != null
    Step(
        step = 2,
        title = stringResource(if (isChanged) R.string.setup_host_key_changed_title else R.string.setup_host_key_title),
        actions = {
            TetherButton(
                text = stringResource(
                    if (isChanged) R.string.setup_host_key_approve_new else R.string.setup_host_key_approve,
                ),
                onClick = { onEvent(SetupEvent.ApproveHostKey(test.offered)) },
            )
            TetherButton(
                text = stringResource(R.string.setup_host_key_reject),
                style = TetherButtonStyle.Secondary,
                onClick = { onEvent(SetupEvent.RejectHostKey) },
            )
        },
    ) {
        SecondaryText(
            stringResource(if (isChanged) R.string.setup_host_key_changed_body else R.string.setup_host_key_body),
        )
        if (test.previous != null) {
            Labeled(stringResource(R.string.setup_host_key_old)) { Fingerprint(test.previous) }
            Labeled(stringResource(R.string.setup_host_key_new)) { Fingerprint(test.offered) }
        } else {
            Fingerprint(test.offered)
        }
        Labeled(stringResource(R.string.setup_host_key_check)) {
            CommandField(command = test.offered.inspectCommand)
        }
    }
}

/** Setiap langkah punya judul panel sendiri agar TalkBack mengumumkan perpindahannya. */
@Composable
internal fun Step(
    step: Int,
    title: String,
    actions: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    TetherActionLayout(actions = actions, modifier = Modifier.semantics { paneTitle = title }) {
        Column(verticalArrangement = Arrangement.spacedBy(TetherSpacing.xs)) {
            val stepDescription = stringResource(R.string.setup_step_description, step, STEP_COUNT)
            Text(
                text = stringResource(R.string.setup_step, step, STEP_COUNT),
                style = TetherTheme.typography.caption,
                color = TetherTheme.colors.textSecondary,
                modifier = Modifier.semantics { contentDescription = stepDescription },
            )
            Text(
                text = title,
                style = TetherTheme.typography.headline,
                modifier = Modifier.semantics { heading() },
            )
        }
        content()
    }
}

@Composable
internal fun Labeled(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(TetherSpacing.sm)) {
        SecondaryText(label)
        content()
    }
}

@Composable
private fun Fingerprint(hostKey: HostKey) {
    Text(text = "${hostKey.type}\n${hostKey.fingerprint}", style = TetherTheme.typography.mono)
}

@Composable
internal fun SecondaryText(text: String) {
    Text(text = text, style = TetherTheme.typography.caption, color = TetherTheme.colors.textSecondary)
}

@Composable
private fun errorText(isInvalid: Boolean, message: Int): String? = if (isInvalid) stringResource(message) else null

@Composable
private fun TunnelError.testMessage(): String = when (this) {
    TunnelError.KeyRejected -> stringResource(R.string.setup_install_key_rejected)
    is TunnelError.RemotePortBusy -> stringResource(R.string.setup_install_port_busy, port.toString())
    else -> message(LocalContext.current)
}

private val HostKey.inspectCommand: String
    get() {
        val name = when {
            type.startsWith("ecdsa") -> "ecdsa"
            type.startsWith("ssh-rsa") -> "rsa"
            else -> "ed25519"
        }
        return "ssh-keygen -lf /etc/ssh/ssh_host_${name}_key.pub"
    }

private class SetupPreviewStates : PreviewParameterProvider<SetupUiState> {
    private val install = SetupUiState.Install(
        username = USERNAME_EXAMPLE,
        remotePort = 15555,
        script = "$(command -v sudo) sh -s <<'TETHER'\nset -e\nuser='tether'\nTETHER",
    )
    private val hostKey = HostKey("ssh-ed25519", "AAAAC3NzaC1lZDI1NTE5AAAAIA==")

    override val values = sequenceOf(
        SetupUiState.Form(VpsConfig(HOST_EXAMPLE, 22, "Admin"), setOf(VpsField.Username)),
        install.copy(test = TestState.Failed(TunnelError.KeyRejected)),
        install.copy(test = TestState.ConfirmHostKey(hostKey, previous = null)),
        install.copy(test = TestState.ConfirmHostKey(hostKey, previous = hostKey)),
        SetupUiState.Adb(PairingState.Idle),
        SetupUiState.Adb(PairingState.WaitingForCode(port = 40001)),
        SetupUiState.Adb(PairingState.Failed(AdbError.ServiceNotFound)),
        SetupUiState.Finish("adb connect 127.0.0.1:15555"),
    )
}

@ThemePreviews
@Composable
private fun SetupScreenPreview(@PreviewParameter(SetupPreviewStates::class) state: SetupUiState) {
    TetherTheme {
        SetupScreen(
            state = state,
            isUsbDebuggingOn = false,
            onEvent = {},
            onBack = {},
            onOpenDeveloperOptions = {},
            onOpenNotificationSettings = {},
        )
    }
}
