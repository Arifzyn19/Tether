package com.arprojects.tether.core.connection

import com.arprojects.tether.core.adb.AdbClient
import com.arprojects.tether.core.data.SshKeyStore
import com.arprojects.tether.core.data.VpsStore
import com.arprojects.tether.core.model.ConnectionProblem
import com.arprojects.tether.core.model.ConnectionState
import com.arprojects.tether.core.model.SshKeyPair
import com.arprojects.tether.core.model.TunnelError
import com.arprojects.tether.core.tunnel.TunnelClient
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withTimeoutOrNull

/** Koneksi yang putus lebih cepat dari ini dianggap gagal, agar backoff tidak terus kembali ke nol. */
private val StableConnection = 30.seconds

/**
 * Sesi lama yang macet bisa memegang port sampai TCP di VPS menyerah, sekitar 15 menit. Batasnya jauh di atas itu
 * agar koneksi tanpa pengawasan tidak berhenti padahal akan pulih sendiri.
 */
private val RemotePortRefusalLimit = 30.minutes
private val WifiCheckTimeout = 1.seconds

internal class ConnectionEngine(
    private val adb: AdbClient,
    private val tunnelClient: TunnelClient,
    private val vpsStore: VpsStore,
    private val keyStore: SshKeyStore,
    private val networkMonitor: NetworkMonitor,
    private val backoff: Backoff,
    private val elapsedMillis: () -> Long,
) {
    /** Berjalan sampai dibatalkan atau sampai ada masalah yang butuh tindakan user. */
    suspend fun run(onState: (ConnectionState) -> Unit) {
        val keyPair = keyStore.load()
        val problem = if (keyPair == null) {
            ConnectionProblem.KeyMissing
        } else {
            coroutineScope {
                val network = networkMonitor.defaultNetwork.stateIn(this)
                keepConnected(keyPair, network, onState).also { coroutineContext.cancelChildren() }
            }
        }
        onState(ConnectionState.ActionRequired(problem))
    }

    private suspend fun keepConnected(
        keyPair: SshKeyPair,
        network: StateFlow<Long?>,
        onState: (ConnectionState) -> Unit,
    ): ConnectionProblem {
        var failures = 0
        var portRefusedSince: Long? = null
        while (true) {
            if (network.value == null) {
                portRefusedSince = null
                onState(ConnectionState.Reconnecting(TunnelError.NoNetwork))
                network.first { it != null }
                onState(ConnectionState.ConnectingVps)
            }
            prepareAdb(onState)?.let { return it }
            // Jaringan bisa berganti selama ADB disiapkan.
            val currentNetwork = network.value ?: continue

            var connectedAt: Long? = null
            val error = whileOnNetwork(network, currentNetwork) {
                holdTunnel(keyPair) {
                    val now = elapsedMillis()
                    connectedAt = now
                    onState(ConnectionState.Connected(now))
                }
            }
            if (error == null) {
                failures = 0
                portRefusedSince = null
                onState(ConnectionState.Reconnecting(TunnelError.ConnectionLost))
                continue
            }
            error.asProblem()?.let { return it }
            portRefusedSince = if (error is TunnelError.RemotePortBusy) portRefusedSince ?: elapsedMillis() else null
            if (portRefusedSince.isOlderThan(RemotePortRefusalLimit)) return ConnectionProblem.RemotePortRefused

            onState(ConnectionState.Reconnecting(error))
            if (connectedAt.isOlderThan(StableConnection)) failures = 0
            withTimeoutOrNull(backoff.delayFor(failures++)) { network.first { it != currentNetwork } }
        }
    }

    /** Mode TCP hilang saat HP restart atau debugging dimatikan, jadi diperiksa di setiap percobaan. */
    private suspend fun prepareAdb(onState: (ConnectionState) -> Unit): ConnectionProblem? {
        if (adb.isTcpReady()) return null
        if (adb.canRestoreWirelessDebugging) awaitWifi(onState)
        onState(ConnectionState.PreparingAdb)
        adb.enableTcp()?.let { return ConnectionProblem.AdbNotReady(it) }
        onState(ConnectionState.ConnectingVps)
        return null
    }

    /** Setelah HP menyala, data seluler biasanya siap lebih dulu daripada WiFi. */
    private suspend fun awaitWifi(onState: (ConnectionState) -> Unit) {
        val isOnWifi = networkMonitor.isOnWifi
        // Sistem melaporkan WiFi yang sudah tersambung sesaat setelah diminta, bukan seketika.
        if (withTimeoutOrNull(WifiCheckTimeout) { isOnWifi.first { it } } == true) return
        onState(ConnectionState.WaitingForWifi)
        isOnWifi.first { it }
    }

    private suspend fun holdTunnel(keyPair: SshKeyPair, onOpened: () -> Unit): TunnelError {
        val profile = vpsStore.profile.filterNotNull().first()
        return tunnelClient.withTunnel(profile.config, keyPair, profile.approvedHostKey) {
            onOpened()
            awaitCancellation()
        } ?: TunnelError.ConnectionLost
    }

    /**
     * `null` jika jaringan berganti lebih dulu. Socket lama tidak pernah pulih di jaringan baru, jadi tidak perlu
     * menunggu keepalive menyadarinya.
     */
    private suspend fun whileOnNetwork(
        network: StateFlow<Long?>,
        current: Long,
        block: suspend () -> TunnelError,
    ): TunnelError? = coroutineScope {
        val work = async { block() }
        val change = async { network.first { it != current } }
        select {
            work.onAwait { it }
            change.onAwait { null }
        }.also { coroutineContext.cancelChildren() }
    }

    private fun Long?.isOlderThan(age: Duration): Boolean =
        this != null && elapsedMillis() - this >= age.inWholeMilliseconds
}

private fun TunnelError.asProblem(): ConnectionProblem? = when (this) {
    TunnelError.KeyRejected -> ConnectionProblem.KeyRejected
    is TunnelError.HostKeyChanged -> ConnectionProblem.HostKeyChanged
    is TunnelError.HostKeyUnknown -> ConnectionProblem.HostKeyNotApproved
    TunnelError.NoNetwork,
    TunnelError.HostNotFound,
    TunnelError.HostUnreachable,
    TunnelError.ConnectionLost,
    is TunnelError.RemotePortBusy,
    -> null
}
