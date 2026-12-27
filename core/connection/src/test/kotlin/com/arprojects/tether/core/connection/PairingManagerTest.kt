package com.arprojects.tether.core.connection

import com.arprojects.tether.core.model.AdbError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PairingManagerTest {

    private val adb = FakeAdbClient().apply { isReady = false }
    private val host = FakeForegroundHost()

    @Test
    fun `port ditemukan lalu kode dibalas sampai ADB siap`() = runTest {
        val manager = started()
        assertEquals(PairingState.WaitingForCode(port = null), manager.state.value)
        adb.pairingPort.value = 40001
        runCurrent()
        assertEquals(PairingState.WaitingForCode(port = 40001), manager.state.value)
        reply(manager, "482910")
        assertEquals(PairingState.Ready, manager.state.value)
        assertEquals(listOf(40001 to "482910"), adb.pairings)
        assertEquals(1, host.starts)
    }

    @Test
    fun `kode salah bisa diulang dan tiap percobaan berbeda`() = runTest {
        adb.pairingPort.value = 40001
        val manager = started()
        reply(manager, "111111")
        assertEquals(PairingState.WaitingForCode(40001, PairingNotice.Rejected, attempt = 1), manager.state.value)
        reply(manager, "222222")
        assertEquals(PairingState.WaitingForCode(40001, PairingNotice.Rejected, attempt = 2), manager.state.value)
        reply(manager, "482910")
        assertEquals(PairingState.Ready, manager.state.value)
    }

    @Test
    fun `tanpa discovery port bisa diisi sendiri`() = runTest {
        val manager = started()
        reply(manager, "482910")
        assertEquals(PairingState.WaitingForCode(null, PairingNotice.PortNeeded, attempt = 1), manager.state.value)
        reply(manager, "37123 482910")
        assertEquals(PairingState.Ready, manager.state.value)
        assertEquals(listOf(37123 to "482910"), adb.pairings)
    }

    @Test
    fun `aktivasi gagal setelah pairing dilaporkan`() = runTest {
        adb.pairingPort.value = 40001
        adb.enableError = AdbError.ServiceNotFound
        val manager = started()
        reply(manager, "482910")
        assertEquals(PairingState.Failed(AdbError.ServiceNotFound), manager.state.value)
    }

    @Test
    fun `batal menghentikan pairing`() = runTest {
        adb.pairingPort.value = 40001
        val manager = started()
        manager.cancel()
        runCurrent()
        reply(manager, "482910")
        assertEquals(PairingState.Idle, manager.state.value)
        assertEquals(emptyList<Pair<Int, String>>(), adb.pairings)
    }

    @Test
    fun `tanpa notifikasi pairing tidak dimulai`() = runTest {
        host.visible = false
        assertEquals(PairingState.NotificationsDisabled, started().state.value)
        assertEquals(0, host.starts)
    }

    @Test
    fun `format balasan`() {
        assertEquals(null to "482910", parse(" 482910 "))
        assertEquals(37123 to "482910", parse("37123 482910"))
        assertEquals(37123 to "482910", parse("192.168.1.5:37123 482910"))
        listOf("", "48291", "4829101", "482 910 1", "99999 482910", "0 482910", "abc").forEach { assertNull(parse(it)) }
    }

    private fun parse(text: String) = parsePairingReply(text)?.let { it.port to it.code }

    private fun TestScope.started() = PairingManager(adb, host, backgroundScope).also {
        it.startPairing()
        runCurrent()
    }

    private fun TestScope.reply(manager: PairingManager, text: String) {
        manager.submitReply(text)
        runCurrent()
    }
}
