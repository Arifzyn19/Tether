package com.arprojects.tether.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onEditVps: () -> Unit,
    onSetupAdb: () -> Unit,
    onExit: (SettingsExit) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnExit by rememberUpdatedState(onExit)
    LaunchedEffect(state.exit) {
        state.exit?.let { currentOnExit(it) }
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshAdbTcp()
        onPauseOrDispose {}
    }
    SettingsScreen(
        state = state,
        onBack = onBack,
        onEvent = { event ->
            when (event) {
                SettingsEvent.OpenVps -> onEditVps()
                is SettingsEvent.OpenDialog -> viewModel.openDialog(event.dialog)
                SettingsEvent.DismissDialog -> viewModel.dismissDialog()
                is SettingsEvent.SaveRemotePort -> viewModel.saveRemotePort(event.text)
                SettingsEvent.ConfirmReset -> viewModel.reset()
                SettingsEvent.OpenAdbSetup -> onSetupAdb()
                SettingsEvent.ConfirmAdbTcpOff -> viewModel.turnOffAdbTcp()
            }
        },
    )
}
