package com.arprojects.tether.core.model

sealed interface ConnectionState {
    data object NotConfigured : ConnectionState
    data object Disconnected : ConnectionState
    data object PreparingAdb : ConnectionState
    data object ConnectingVps : ConnectionState
    data object Connected : ConnectionState
    data object Reconnecting : ConnectionState
    data class ActionRequired(val problem: ConnectionProblem) : ConnectionState
}

/** Masalah yang tidak sembuh sendiri, sehingga reconnect berhenti dan menunggu user. */
sealed interface ConnectionProblem {
    data object KeyRejected : ConnectionProblem
    data object HostKeyChanged : ConnectionProblem
}
