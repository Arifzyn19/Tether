package com.arprojects.tether.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onEditVps: () -> Unit,
    onSetupAdb: () -> Unit,
    onOpenBattery: () -> Unit,
    onOpenLog: () -> Unit,
    onExit: (SettingsExit) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnExit by rememberUpdatedState(onExit)
    LaunchedEffect(state.exit) {
        state.exit?.let { currentOnExit(it) }
    }
    val context = LocalContext.current
    var isBatteryUnrestricted by remember { mutableStateOf(context.isBatteryUnrestricted()) }
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshAdb()
        isBatteryUnrestricted = context.isBatteryUnrestricted()
        onPauseOrDispose {}
    }
    SettingsScreen(
        state = state,
        isBatteryUnrestricted = isBatteryUnrestricted,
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
                is SettingsEvent.SetAutoStart -> viewModel.setAutoStart(event.enabled)
                SettingsEvent.ConfirmAdbRestore -> viewModel.grantAdbRestore()
                SettingsEvent.OpenBattery -> onOpenBattery()
                SettingsEvent.OpenLog -> onOpenLog()
            }
        },
    )
}
