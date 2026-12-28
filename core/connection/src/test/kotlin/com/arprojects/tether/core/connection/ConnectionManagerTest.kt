package com.arprojects.tether.core.connection

import com.arprojects.tether.core.data.SshKeyStore
import com.arprojects.tether.core.data.VpsStore
import com.arprojects.tether.core.model.AdbError
import com.arprojects.tether.core.model.ConnectionProblem
import com.arprojects.tether.core.model.ConnectionState
import com.arprojects.tether.core.model.HostKey
import com.arprojects.tether.core.model.SshKeyPair
import com.arprojects.tether.core.model.TunnelError
import com.arprojects.tether.core.model.VpsConfig
import com.arprojects.tether.core.model.VpsProfile
import com.arprojects.tether.core.tunnel.TunnelClient
import kotlin.random.Random
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val WIFI = 1L
private const val CELLULAR = 2L

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectionManagerTest {

    private val store = FakeVpsStore()
    private val keyStore = FakeKeyStore()
    private val network = MutableStateFlow<Long?>(WIFI)
    private val wifi = MutableStateFlow(true)
    private val changes = mutableListOf<ConnectionState>()
    private val tunnel = FakeTunnelClient()
    private val host = FakeForegroundHost()
    private val adb = FakeAdbClient()

    @Test
    fun `tanpa setup selesai status belum disetel`() = runTest {
        store.profile.value = store.profile.value?.copy(isVerified = false)
        assertEquals(ConnectionState.NotConfigured, manager().current())
    }

    @Test
    fun `menyambung sampai tersambung`() = runTest {
        val manager = manager()
        assertEquals(ConnectionState.Disconnected, manager.current())
        manager.connect()
        assertTrue(manager.current() is ConnectionState.Connected)
        assertEquals(1, host.starts)
    }

    @Test
    fun `tanpa notifikasi koneksi tidak dimulai`() = runTest {
        host.visible = false
        val manager = manager()
        manager.connect()
        assertEquals(problem(ConnectionProblem.NotificationsDisabled), manager.current())
        assertEquals(0, tunnel.attempts)
        assertEquals(0, host.starts)
    }

    @Test
    fun `putus sendiri lalu pulih`() = runTest {
        val manager = manager()
        manager.connect()
        manager.current()
        tunnel.drop(TunnelError.ConnectionLost)
        assertEquals(ConnectionState.Reconnecting(TunnelError.ConnectionLost), manager.current())
        advanceTimeBy(1.minutes)
        assertTrue(manager.current() is ConnectionState.Connected)
    }

    @Test
    fun `port yang masih tertahan dicoba lagi`() = runTest {
        tunnel.failWith = TunnelError.RemotePortBusy(15555)
        val manager = manager()
        manager.connect()
        assertEquals(ConnectionState.Reconnecting(TunnelError.RemotePortBusy(15555)), manager.current())
        tunnel.failWith = null
        advanceTimeBy(1.minutes)
        assertTrue(manager.current() is ConnectionState.Connected)
    }

    @Test
    fun `port yang ditolak terlalu lama berhenti dicoba dan meminta tindakan`() = runTest {
        tunnel.failWith = TunnelError.RemotePortBusy(15555)
        val manager = manager()
        manager.connect()
        advanceTimeBy(29.minutes)
        assertEquals(ConnectionState.Reconnecting(TunnelError.RemotePortBusy(15555)), manager.current())
        advanceTimeBy(2.minutes)
        assertEquals(problem(ConnectionProblem.RemotePortRefused), manager.current())
        val attempts = tunnel.attempts
        advanceTimeBy(60.minutes)
        manager.current()
        assertEquals(attempts, tunnel.attempts)
    }

    @Test
    fun `port yang baru lepas setelah 20 menit tetap pulih sendiri`() = runTest {
        tunnel.failWith = TunnelError.RemotePortBusy(15555)
        val manager = manager()
        manager.connect()
        advanceTimeBy(20.minutes)
        tunnel.failWith = null
        advanceTimeBy(1.minutes)
        assertTrue(manager.current() is ConnectionState.Connected)
    }

    @Test
    fun `lama penolakan port dihitung ulang setelah gangguan lain`() = runTest {
        tunnel.failWith = TunnelError.RemotePortBusy(15555)
        val manager = manager()
        manager.connect()
        advanceTimeBy(20.minutes)
        network.value = null
        advanceTimeBy(60.minutes)
        network.value = WIFI
        advanceTimeBy(20.minutes)
        tunnel.failWith = TunnelError.HostUnreachable
        advanceTimeBy(1.minutes)
        tunnel.failWith = TunnelError.RemotePortBusy(15555)
        advanceTimeBy(20.minutes)
        assertEquals(ConnectionState.Reconnecting(TunnelError.RemotePortBusy(15555)), manager.current())
    }

    @Test
    fun `mode pesawat menunggu tanpa mencoba lalu langsung pulih`() = runTest {
        val manager = manager()
        manager.connect()
        manager.current()
        network.value = null
        assertEquals(ConnectionState.Reconnecting(TunnelError.NoNetwork), manager.current())
        advanceTimeBy(60.minutes)
        assertEquals(1, tunnel.attempts)
        val before = currentTime
        network.value = WIFI
        assertTrue(manager.current() is ConnectionState.Connected)
        assertEquals(before, currentTime)
    }

    @Test
    fun `pindah jaringan membuka tunnel baru`() = runTest {
        val manager = manager()
        manager.connect()
        manager.current()
        network.value = CELLULAR
        assertTrue(manager.current() is ConnectionState.Connected)
        assertEquals(2, tunnel.attempts)
        assertEquals(1, tunnel.open)
    }

    @Test
    fun `jaringan kembali memotong backoff`() = runTest {
        tunnel.failWith = TunnelError.HostUnreachable
        val manager = manager()
        manager.connect()
        advanceTimeBy(5.minutes)
        manager.current()
        tunnel.failWith = null
        network.value = CELLULAR
        assertTrue(manager.current() is ConnectionState.Connected)
    }

    @Test
    fun `key ditolak menghentikan reconnect`() = runTest {
        tunnel.failWith = TunnelError.KeyRejected
        val manager = manager()
        manager.connect()
        assertEquals(problem(ConnectionProblem.KeyRejected), manager.current())
        advanceTimeBy(60.minutes)
        assertEquals(1, tunnel.attempts)
    }

    @Test
    fun `host key berubah menghentikan reconnect`() = runTest {
        tunnel.failWith = TunnelError.HostKeyChanged(HostKey("a", ""), HostKey("a", "AAAA"))
        val manager = manager()
        manager.connect()
        assertEquals(problem(ConnectionProblem.HostKeyChanged), manager.current())
        advanceTimeBy(60.minutes)
        assertEquals(1, tunnel.attempts)
    }

    @Test
    fun `key hilang meminta tindakan`() = runTest {
        keyStore.keyPair = null
        val manager = manager()
        manager.connect()
        assertEquals(problem(ConnectionProblem.KeyMissing), manager.current())
    }

    @Test
    fun `putuskan menutup tunnel dan tidak menyambung lagi`() = runTest {
        val manager = manager()
        manager.connect()
        manager.current()
        manager.disconnect()
        assertEquals(0, tunnel.open)
        assertEquals(ConnectionState.Disconnected, manager.current())
        network.value = CELLULAR
        advanceTimeBy(60.minutes)
        assertEquals(1, tunnel.attempts)
    }

    @Test
    fun `bisa tersambung lagi setelah masalah diselesaikan`() = runTest {
        tunnel.failWith = TunnelError.KeyRejected
        val manager = manager()
        manager.connect()
        manager.current()
        tunnel.failWith = null
        manager.connect()
        assertTrue(manager.current() is ConnectionState.Connected)
    }

    @Test
    fun `ADB disiapkan sebelum tunnel dibuka`() = runTest {
        adb.isReady = false
        val gate = CompletableDeferred<Unit>()
        adb.enableGate = gate
        val manager = manager()
        manager.connect()
        assertEquals(ConnectionState.PreparingAdb, manager.current())
        assertEquals(0, tunnel.attempts)
        gate.complete(Unit)
        assertTrue(manager.current() is ConnectionState.Connected)
    }

    @Test
    fun `ADB yang gagal disiapkan meminta tindakan`() = runTest {
        adb.isReady = false
        adb.enableError = AdbError.PairingRequired
        val manager = manager()
        manager.connect()
        assertEquals(problem(ConnectionProblem.AdbNotReady(AdbError.PairingRequired)), manager.current())
        assertEquals(0, tunnel.attempts)
    }

    @Test
    fun `mode TCP yang hilang diaktifkan lagi saat menyambung ulang`() = runTest {
        val manager = manager()
        manager.connect()
        manager.current()
        adb.isReady = false
        network.value = CELLULAR
        assertTrue(manager.current() is ConnectionState.Connected)
        assertEquals(1, adb.enables)
    }

    @Test
    fun `setelah restart menunggu WiFi lalu lanjut sendiri`() = runTest {
        adb.isReady = false
        adb.canRestoreWirelessDebugging = true
        wifi.value = false
        val manager = manager()
        manager.connect()
        advanceTimeBy(60.minutes)
        assertEquals(ConnectionState.WaitingForWifi, manager.current())
        assertEquals(0, adb.enables)
        wifi.value = true
        assertTrue(manager.current() is ConnectionState.Connected)
    }

    @Test
    fun `tanpa izin memulihkan ADB tidak menunggu WiFi`() = runTest {
        adb.isReady = false
        adb.enableError = AdbError.ServiceNotFound
        wifi.value = false
        val manager = manager()
        manager.connect()
        assertEquals(problem(ConnectionProblem.AdbNotReady(AdbError.ServiceNotFound)), manager.current())
    }

    @Test
    fun `jaringan hilang saat ADB disiapkan ditunggu kembali`() = runTest {
        adb.isReady = false
        val gate = CompletableDeferred<Unit>()
        adb.enableGate = gate
        val manager = manager()
        manager.connect()
        manager.current()
        network.value = null
        gate.complete(Unit)
        assertEquals(ConnectionState.Reconnecting(TunnelError.NoNetwork), manager.current())
        network.value = CELLULAR
        assertTrue(manager.current() is ConnectionState.Connected)
    }

    @Test
    fun `setiap perubahan status dicatat sekali`() = runTest {
        tunnel.failWith = TunnelError.HostUnreachable
        val manager = manager()
        manager.connect()
        advanceTimeBy(5.minutes)
        manager.disconnect()
        manager.disconnect()
        assertEquals(
            listOf(
                ConnectionState.ConnectingVps,
                ConnectionState.Reconnecting(TunnelError.HostUnreachable),
                ConnectionState.Disconnected,
            ),
            changes,
        )
    }

    @Test
    fun `fingerprint yang belum disetujui meminta tindakan`() = runTest {
        tunnel.failWith = TunnelError.HostKeyUnknown(HostKey("a", "AAAA"))
        val manager = manager()
        manager.connect()
        assertEquals(problem(ConnectionProblem.HostKeyNotApproved), manager.current())
    }

    @Test
    fun `koneksi yang terus putus seketika tidak mengulang dari jeda terpendek`() = runTest {
        val manager = manager()
        manager.connect()
        repeat(6) {
            manager.current()
            tunnel.drop(TunnelError.ConnectionLost)
            while (manager.current() !is ConnectionState.Connected) advanceTimeBy(1.seconds)
        }
        tunnel.drop(TunnelError.ConnectionLost)
        manager.current()
        advanceTimeBy(10.seconds)
        assertEquals(ConnectionState.Reconnecting(TunnelError.ConnectionLost), manager.current())
    }

    @Test
    fun `putus setelah lama stabil disambung lagi dalam satu detik`() = runTest {
        tunnel.failWith = TunnelError.HostUnreachable
        val manager = manager()
        manager.connect()
        advanceTimeBy(10.minutes)
        manager.current()
        tunnel.failWith = null
        advanceTimeBy(31.seconds)
        assertTrue(manager.current() is ConnectionState.Connected)

        advanceTimeBy(1.minutes)
        tunnel.drop(TunnelError.ConnectionLost)
        manager.current()
        advanceTimeBy(1.seconds)
        assertTrue(manager.current() is ConnectionState.Connected)
    }

    @Test
    fun `putuskan saat menunggu WiFi menghentikan semuanya`() = runTest {
        adb.isReady = false
        adb.canRestoreWirelessDebugging = true
        wifi.value = false
        val manager = manager()
        manager.connect()
        advanceTimeBy(1.minutes)
        assertEquals(ConnectionState.WaitingForWifi, manager.current())
        manager.disconnect()
        wifi.value = true
        advanceTimeBy(1.minutes)
        assertEquals(ConnectionState.Disconnected, manager.current())
        assertEquals(0, adb.enables)
        assertEquals(0, tunnel.attempts)
    }

    @Test
    fun `sambungkan dua kali hanya membuka satu tunnel`() = runTest {
        val manager = manager()
        manager.connect()
        manager.current()
        manager.connect()
        manager.current()
        assertEquals(1, tunnel.open)
    }

    private fun problem(problem: ConnectionProblem) = ConnectionState.ActionRequired(problem)

    private fun TestScope.manager() = ConnectionManager(
        engine = ConnectionEngine(
            adb = adb,
            tunnelClient = tunnel,
            vpsStore = store,
            keyStore = keyStore,
            networkMonitor = object : NetworkMonitor {
                override val defaultNetwork = network
                override val isOnWifi = wifi
            },
            backoff = Backoff(Random(1)),
            elapsedMillis = { currentTime },
        ),
        foregroundHost = host,
        scope = backgroundScope,
        vpsStore = store,
        onStateChanged = changes::add,
    )

    context(scope: TestScope)
    private suspend fun ConnectionManager.current(): ConnectionState {
        scope.runCurrent()
        return state.first()
    }
}

private class FakeTunnelClient : TunnelClient {
    var failWith: TunnelError? = null
    var attempts = 0
    var open = 0
    private var dropped = CompletableDeferred<TunnelError>()

    fun drop(error: TunnelError) {
        dropped.complete(error)
        dropped = CompletableDeferred()
    }

    override suspend fun withTunnel(
        config: VpsConfig,
        keyPair: SshKeyPair,
        approvedHostKey: HostKey?,
        block: suspend () -> Unit,
    ): TunnelError? {
        attempts++
        failWith?.let { return it }
        open++
        try {
            return coroutineScope {
                val work = async { block() }
                select {
                    dropped.onAwait { it }
                    work.onAwait { null }
                }.also { work.cancel() }
            }
        } finally {
            open--
        }
    }
}

internal class FakeForegroundHost : ForegroundHost {
    var visible = true
    var starts = 0
    override fun canShowNotification() = visible
    override fun start() {
        starts++
    }
}

private class FakeKeyStore : SshKeyStore {
    var keyPair: SshKeyPair? = SshKeyPair(ByteArray(32), ByteArray(32))
    override suspend fun load() = keyPair
    override suspend fun getOrCreate() = checkNotNull(keyPair)
    override suspend fun delete() {
        keyPair = null
    }
}

private class FakeVpsStore : VpsStore {
    override val profile = MutableStateFlow<VpsProfile?>(
        VpsProfile(VpsConfig("vps", 22, "tether"), HostKey("ssh-ed25519", "AAAA"), isVerified = true),
    )

    override suspend fun saveConfig(config: VpsConfig) = error("tidak dipakai")
    override suspend fun approveHostKey(hostKey: HostKey) = error("tidak dipakai")
    override suspend fun markVerified() = error("tidak dipakai")
    override suspend fun clear() = error("tidak dipakai")
}
