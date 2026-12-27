package com.arprojects.tether.feature.setup

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SetupRoute(
    onExit: () -> Unit,
    onDone: () -> Unit,
    viewModel: SetupViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnDone by rememberUpdatedState(onDone)
    val isDone = state == SetupUiState.Done
    LaunchedEffect(isDone) {
        if (isDone) currentOnDone()
    }

    val backEvent = state.backEvent
    BackHandler(enabled = backEvent != null) { backEvent?.let(viewModel::onEvent) }
    SetupScreen(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = { if (backEvent == null) onExit() else viewModel.onEvent(backEvent) },
    )
}

/** `null` berarti keluar dari setup. */
private val SetupUiState.backEvent: SetupEvent?
    get() = when (this) {
        is SetupUiState.Install ->
            if (test is TestState.ConfirmHostKey) SetupEvent.RejectHostKey else SetupEvent.BackToForm

        else -> null
    }
