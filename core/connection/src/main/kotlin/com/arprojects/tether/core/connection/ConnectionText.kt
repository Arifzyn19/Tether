package com.arprojects.tether.core.connection

import android.content.Context
import androidx.annotation.StringRes
import com.arprojects.tether.core.model.AdbError
import com.arprojects.tether.core.model.ConnectionProblem
import com.arprojects.tether.core.model.ConnectionState
import com.arprojects.tether.core.model.TunnelError

@get:StringRes
val ConnectionState.titleRes: Int
    get() = when (this) {
        ConnectionState.NotConfigured -> R.string.connection_not_configured
        ConnectionState.Disconnected -> R.string.connection_disconnected
        ConnectionState.WaitingForWifi -> R.string.connection_waiting_for_wifi
        ConnectionState.PreparingAdb -> R.string.connection_preparing_adb
        ConnectionState.ConnectingVps -> R.string.connection_connecting_vps
        is ConnectionState.Connected -> R.string.connection_connected
        is ConnectionState.Reconnecting -> R.string.connection_reconnecting
        is ConnectionState.ActionRequired -> R.string.connection_action_required
    }

/** Penjelasan di bawah judul status, jika ada. */
fun ConnectionState.detail(context: Context): String? = when (this) {
    ConnectionState.WaitingForWifi -> context.getString(R.string.connection_waiting_for_wifi_body)
    is ConnectionState.Reconnecting -> cause.message(context)
    is ConnectionState.ActionRequired -> context.getString(problem.messageRes)
    else -> null
}

@get:StringRes
val ConnectionProblem.messageRes: Int
    get() = when (this) {
        ConnectionProblem.KeyRejected -> R.string.connection_problem_key_rejected
        ConnectionProblem.KeyMissing -> R.string.connection_problem_key_missing
        ConnectionProblem.HostKeyNotApproved -> R.string.connection_problem_host_key_not_approved
        ConnectionProblem.HostKeyChanged -> R.string.connection_problem_host_key_changed
        ConnectionProblem.RemotePortRefused -> R.string.connection_problem_remote_port_refused
        ConnectionProblem.NotificationsDisabled -> R.string.connection_problem_notifications_disabled
        is ConnectionProblem.AdbNotReady -> error.messageRes
    }

@get:StringRes
val AdbError.messageRes: Int
    get() = when (this) {
        AdbError.ServiceNotFound -> R.string.adb_error_service_not_found
        AdbError.LocalNetworkDenied -> R.string.adb_error_local_network_denied
        AdbError.Unreachable -> R.string.adb_error_unreachable
        AdbError.PairingRequired -> R.string.adb_error_pairing_required
        AdbError.PairingRejected -> R.string.pairing_notice_rejected
        AdbError.TcpNotStarted -> R.string.adb_error_tcp_not_started
        AdbError.TcpStillOn -> R.string.adb_error_tcp_still_on
        AdbError.PermissionNotGranted -> R.string.adb_error_permission_not_granted
    }

@get:StringRes
val PairingState.WaitingForCode.messageRes: Int
    get() = when (notice) {
        null -> if (port == null) R.string.pairing_waiting_dialog else R.string.pairing_waiting_code
        PairingNotice.InvalidReply -> R.string.pairing_notice_invalid
        PairingNotice.PortNeeded -> R.string.pairing_notice_port_needed
        PairingNotice.Rejected -> R.string.pairing_notice_rejected
        PairingNotice.Unreachable -> R.string.pairing_notice_unreachable
    }

fun TunnelError.message(context: Context): String = when (this) {
    TunnelError.NoNetwork -> context.getString(R.string.connection_error_no_network)
    TunnelError.HostNotFound -> context.getString(R.string.connection_error_host_not_found)
    TunnelError.HostUnreachable -> context.getString(R.string.connection_error_host_unreachable)
    TunnelError.ConnectionLost -> context.getString(R.string.connection_error_connection_lost)
    is TunnelError.RemotePortBusy -> context.getString(R.string.connection_error_remote_port_busy, port.toString())
    TunnelError.KeyRejected -> context.getString(R.string.connection_problem_key_rejected)
    is TunnelError.HostKeyUnknown -> context.getString(R.string.connection_problem_host_key_not_approved)
    is TunnelError.HostKeyChanged -> context.getString(R.string.connection_problem_host_key_changed)
}
