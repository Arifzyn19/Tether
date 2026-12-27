package com.arprojects.tether.feature.setup

import com.arprojects.tether.core.connection.PairingState
import com.arprojects.tether.core.model.HostKey
import com.arprojects.tether.core.model.TunnelError
import com.arprojects.tether.core.model.VpsConfig
import com.arprojects.tether.core.model.VpsField

sealed interface SetupUiState {
    data object Loading : SetupUiState

    data class Form(val initial: VpsConfig?, val invalidFields: Set<VpsField> = emptySet()) : SetupUiState

    data class Install(
        val username: String,
        val remotePort: Int,
        val script: String,
        val test: TestState = TestState.Idle,
    ) : SetupUiState

    data class Adb(val pairing: PairingState) : SetupUiState

    data class Finish(val adbCommand: String) : SetupUiState

    data object Done : SetupUiState
}

sealed interface TestState {
    data object Idle : TestState
    data object Running : TestState
    data class ConfirmHostKey(val offered: HostKey, val previous: HostKey?) : TestState
    data class Failed(val error: TunnelError) : TestState
}

sealed interface SetupEvent {
    data class SubmitForm(val host: String, val sshPort: String, val username: String) : SetupEvent
    data object Test : SetupEvent
    data class ApproveHostKey(val hostKey: HostKey) : SetupEvent
    data object RejectHostKey : SetupEvent
    data object BackToForm : SetupEvent
    data object StartPairing : SetupEvent
    data object CancelPairing : SetupEvent
    data class ActivateAdb(val port: String) : SetupEvent
    data object Connect : SetupEvent
}
