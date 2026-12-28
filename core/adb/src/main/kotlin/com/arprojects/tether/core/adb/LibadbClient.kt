package com.arprojects.tether.core.adb

import android.os.Build
import com.arprojects.tether.core.data.AdbKeyStore
import com.arprojects.tether.core.model.AdbError
import io.github.muntashirakon.adb.AdbAuthenticationFailedException
import io.github.muntashirakon.adb.AdbConnection
import io.github.muntashirakon.adb.AdbPairingRequiredException
import io.github.muntashirakon.adb.PairingConnectionCtx
import java.io.IOException
import java.net.ConnectException
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val LOOPBACK = "127.0.0.1"

/** Nama yang muncul di daftar perangkat tersambung pada Debugging nirkabel. */
private const val CLIENT_NAME = "Tether"
private const val PROBE_TIMEOUT_MILLIS = 1_000
private const val HANDSHAKE_TIMEOUT_SECONDS = 10L
private val DiscoveryTimeout = 10.seconds

/** Di WiFi yang belum dipercaya, user perlu waktu untuk menyetujui popup Debugging nirkabel. */
private val ApprovalTimeout = 60.seconds
private val GrantTimeout = 10.seconds
private val RequestTimeout = 3.seconds
private val RestartTimeout = 20.seconds
private val PollInterval = 200.milliseconds

/**
 * Sengaja tidak memakai `AbsAdbConnectionManager`: `openStream`-nya bisa menunggu selamanya sambil memegang lock
 * yang dibutuhkan `disconnect`.
 */
internal class LibadbClient(
    private val keyStore: AdbKeyStore,
    private val discovery: AdbDiscovery,
    private val wirelessDebugging: WirelessDebugging,
    private val tcpPort: Int = ADB_TCP_PORT,
) : AdbClient {

    private val pairingScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val pairingPort: Flow<Int?> = discovery.pairingPort

    override suspend fun isTcpReady(): Boolean = withContext(Dispatchers.IO) {
        try {
            Socket().use { it.connect(InetSocketAddress(LOOPBACK, tcpPort), PROBE_TIMEOUT_MILLIS) }
            true
        } catch (_: IOException) {
            false
        }
    }

    override suspend fun pair(port: Int, code: String): AdbError? {
        val identity = keyStore.getOrCreate().toAdbIdentity()
        // Library tidak membuka jalan untuk menghentikan pairing yang sedang berjalan, dan menutupnya dua kali
        // merusak memori native. Pembatalan hanya berhenti menunggu; adbd menutup sesinya bersama dialog kode.
        return pairingScope.async { pairBlocking(port, code, identity) }.await()
    }

    override suspend fun enableTcp(connectPort: Int?): AdbError? = withContext(Dispatchers.IO) {
        if (isTcpReady()) return@withContext null
        if (connectPort == null && !discovery.isAllowed) return@withContext AdbError.LocalNetworkDenied
        val timeout = if (connectPort == null && wirelessDebugging.turnOn()) ApprovalTimeout else DiscoveryTimeout
        val port = connectPort ?: findConnectPort(timeout) ?: return@withContext AdbError.ServiceNotFound
        request(port, "tcpip:$tcpPort") { awaitTcp(ready = true, orElse = AdbError.TcpNotStarted) }
    }

    override suspend fun disableTcp(): AdbError? = withContext(Dispatchers.IO) {
        if (!isTcpReady()) return@withContext null
        request(tcpPort, "usb:") { awaitTcp(ready = false, orElse = AdbError.TcpStillOn) }
    }

    override val canRestoreWirelessDebugging: Boolean
        get() = wirelessDebugging.canTurnOn

    override suspend fun grantRestoreWirelessDebugging(): AdbError? = withContext(Dispatchers.IO) {
        if (wirelessDebugging.canTurnOn) return@withContext null
        val port = when {
            isTcpReady() -> tcpPort
            !discovery.isAllowed -> return@withContext AdbError.LocalNetworkDenied
            else -> findConnectPort(DiscoveryTimeout) ?: return@withContext AdbError.ServiceNotFound
        }
        request(port, "shell:${wirelessDebugging.grantCommand}") { awaitGrant() }
    }

    private suspend fun findConnectPort(timeout: Duration): Int? =
        withTimeoutOrNull(timeout) { discovery.connectPort.filterNotNull().first() }

    private suspend fun request(port: Int, service: String, awaitResult: suspend () -> AdbError?): AdbError? {
        val identity = keyStore.getOrCreate().toAdbIdentity()
        val connection = try {
            AdbConnection.Builder(LOOPBACK, port)
                .setApi(Build.VERSION.SDK_INT)
                .setPrivateKey(identity.privateKey)
                .setCertificate(identity.certificate)
                .setDeviceName(CLIENT_NAME)
                .build()
        } catch (_: IOException) {
            return AdbError.Unreachable
        }
        return try {
            connection.authenticate() ?: run {
                connection.send(service)
                awaitResult()
            }
        } finally {
            connection.close()
        }
    }

    private suspend fun AdbConnection.authenticate(): AdbError? = try {
        val isConnected = runInterruptible { connect(HANDSHAKE_TIMEOUT_SECONDS, TimeUnit.SECONDS, true) }
        if (isConnected) null else AdbError.Unreachable
    } catch (_: AdbPairingRequiredException) {
        AdbError.PairingRequired
    } catch (_: AdbAuthenticationFailedException) {
        AdbError.PairingRequired
    } catch (_: IOException) {
        AdbError.Unreachable
    }

    /**
     * Hasilnya sengaja diabaikan. adbd bisa mati sebelum sempat membalas, dan library bisa melewatkan balasan
     * yang datang terlalu cepat. Yang membuktikan hasilnya adalah port TCP atau izinnya sendiri.
     */
    private suspend fun AdbConnection.send(service: String) {
        withTimeoutOrNull(RequestTimeout) {
            try {
                runInterruptible { open(service) }
            } catch (_: IOException) {
                // Lihat di atas.
            }
        }
    }

    private suspend fun awaitTcp(ready: Boolean, orElse: AdbError): AdbError? =
        await(RestartTimeout, orElse) { isTcpReady() == ready }

    private suspend fun awaitGrant(): AdbError? =
        await(GrantTimeout, orElse = AdbError.PermissionNotGranted) { wirelessDebugging.canTurnOn }

    private suspend fun await(timeout: Duration, orElse: AdbError, condition: suspend () -> Boolean): AdbError? {
        val isReached = withTimeoutOrNull(timeout) {
            while (!condition()) delay(PollInterval)
            true
        }
        return if (isReached == true) null else orElse
    }
}

private fun pairBlocking(port: Int, code: String, identity: AdbIdentity): AdbError? {
    val pairing = PairingConnectionCtx(
        LOOPBACK,
        port,
        code.toByteArray(),
        identity.privateKey,
        identity.certificate,
        CLIENT_NAME,
    )
    return try {
        pairing.start()
        null
    } catch (_: ConnectException) {
        AdbError.Unreachable
    } catch (_: IOException) {
        AdbError.PairingRejected
    } finally {
        try {
            pairing.close()
        } catch (_: NullPointerException) {
            // Library menutup stream yang belum pernah dibuka jika koneksinya gagal sejak awal.
        }
    }
}
