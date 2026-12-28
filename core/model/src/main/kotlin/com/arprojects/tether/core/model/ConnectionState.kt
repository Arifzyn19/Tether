package com.arprojects.tether.core.model

sealed interface ConnectionState {
    data object NotConfigured : ConnectionState
    data object Disconnected : ConnectionState

    /** Debugging nirkabel hanya bisa dinyalakan ulang saat ada WiFi. */
    data object WaitingForWifi : ConnectionState
    data object PreparingAdb : ConnectionState
    data object ConnectingVps : ConnectionState

    /** [sinceMillis] memakai jam `elapsedRealtime`, yang tetap berjalan saat HP tidur. */
    data class Connected(val sinceMillis: Long) : ConnectionState
    data class Reconnecting(val cause: TunnelError) : ConnectionState
    data class ActionRequired(val problem: ConnectionProblem) : ConnectionState
}

/** Masalah yang tidak sembuh sendiri, sehingga reconnect berhenti dan menunggu user. */
sealed interface ConnectionProblem {
    data object KeyRejected : ConnectionProblem
    data object KeyMissing : ConnectionProblem
    data object HostKeyNotApproved : ConnectionProblem
    data object HostKeyChanged : ConnectionProblem

    /** VPS terlalu lama menolak membuka port remote, jadi penyebabnya bukan lagi sesi lama. */
    data object RemotePortRefused : ConnectionProblem
    data object NotificationsDisabled : ConnectionProblem
    data class AdbNotReady(val error: AdbError) : ConnectionProblem
}
