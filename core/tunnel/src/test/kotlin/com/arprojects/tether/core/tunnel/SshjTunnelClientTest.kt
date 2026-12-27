package com.arprojects.tether.core.tunnel

import com.arprojects.tether.core.model.HostKey
import com.arprojects.tether.core.model.SshKeyPair
import com.arprojects.tether.core.model.TunnelError
import com.arprojects.tether.core.model.VpsConfig
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.file.Files
import java.security.SecureRandom
import kotlin.concurrent.thread
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.apache.sshd.server.SshServer
import org.apache.sshd.server.forward.AcceptAllForwardingFilter
import org.apache.sshd.server.keyprovider.SimpleGeneratorHostKeyProvider
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val Loopback = InetAddress.getByName("127.0.0.1")

/** Handshake sungguhan terhadap server SSH di proses yang sama. */
class SshjTunnelClientTest {

    private var acceptKey = true
    private val server = SshServer.setUpDefaultServer().apply {
        host = "127.0.0.1"
        port = 0
        keyPairProvider = SimpleGeneratorHostKeyProvider(
            Files.createTempDirectory("tether").resolve("host_key"),
        ).apply { algorithm = "EC" }
        setPublickeyAuthenticator { _, _, _ -> acceptKey }
        forwardingFilter = AcceptAllForwardingFilter.INSTANCE
        start()
    }
    private val phoneService = ServerSocket(0, 5, Loopback).also { socket ->
        thread(isDaemon = true) {
            runCatching {
                while (true) socket.accept().use { it.getInputStream().copyTo(it.getOutputStream()) }
            }
        }
    }
    private val client = SshjTunnelClient(phoneService.localPort)
    private val keyPair = Ed25519PrivateKeyParameters(SecureRandom()).let {
        SshKeyPair(it.encoded, it.generatePublicKey().encoded)
    }
    private val config = VpsConfig("127.0.0.1", server.port, "tether", freePort())

    @After
    fun tearDown() {
        server.stop(true)
        phoneService.close()
    }

    @Test
    fun `host key baru harus disetujui dulu`() = test {
        val error = client.withTunnel(config, keyPair, approvedHostKey = null) { error("tidak boleh tersambung") }
        assertTrue(error is TunnelError.HostKeyUnknown)
    }

    @Test
    fun `host key yang berubah diblokir`() = test {
        val offered = offeredHostKey()
        val old = offered.copy(encoded = "AAAA")
        val error = client.withTunnel(config, keyPair, old) { error("tidak boleh tersambung") }
        assertEquals(TunnelError.HostKeyChanged(old, offered), error)
    }

    @Test
    fun `koneksi ke port remote sampai ke layanan di HP`() = test {
        val error = client.withTunnel(config, keyPair, offeredHostKey()) {
            val received = withContext(Dispatchers.IO) {
                Socket(Loopback, config.remotePort).use {
                    it.soTimeout = 5_000
                    it.getOutputStream().write("CNXN".toByteArray())
                    it.getInputStream().readNBytes(4).decodeToString()
                }
            }
            assertEquals("CNXN", received)
        }
        assertNull(error)
    }

    @Test
    fun `layanan HP yang mati tidak menjatuhkan tunnel`() = test {
        val hostKey = offeredHostKey()
        val withoutService = SshjTunnelClient(freePort())
        val error = withoutService.withTunnel(config, keyPair, hostKey) {
            repeat(2) {
                val received = withContext(Dispatchers.IO) {
                    Socket(Loopback, config.remotePort).use { it.getInputStream().read() }
                }
                assertEquals(-1, received)
            }
        }
        assertNull(error)
    }

    @Test
    fun `key yang ditolak dikenali`() = test {
        val hostKey = offeredHostKey()
        acceptKey = false
        assertEquals(TunnelError.KeyRejected, client.withTunnel(config, keyPair, hostKey) {})
    }

    @Test
    fun `port remote yang masih dipakai dikenali`() = test {
        val hostKey = offeredHostKey()
        ServerSocket(config.remotePort, 1, Loopback).use {
            assertEquals(
                TunnelError.RemotePortBusy(config.remotePort),
                client.withTunnel(config, keyPair, hostKey) {},
            )
        }
    }

    @Test
    fun `server yang mati di tengah jalan dilaporkan`() = test {
        val hostKey = offeredHostKey()
        val opened = CompletableDeferred<Unit>()
        val result = async {
            client.withTunnel(config, keyPair, hostKey) {
                opened.complete(Unit)
                awaitCancellation()
            }
        }
        opened.await()
        withContext(Dispatchers.IO) { server.stop(true) }
        assertEquals(TunnelError.ConnectionLost, result.await())
    }

    @Test
    fun `pembatalan melepas port remote`() = test {
        val hostKey = offeredHostKey()
        val opened = CompletableDeferred<Unit>()
        val job = launch {
            client.withTunnel(config, keyPair, hostKey) {
                opened.complete(Unit)
                awaitCancellation()
            }
        }
        opened.await()
        job.cancelAndJoin()
        withTimeout(5.seconds) {
            while (client.withTunnel(config, keyPair, hostKey) {} != null) delay(50)
        }
    }

    @Test
    fun `pembatalan tidak menunggu server yang diam`() = test {
        ServerSocket(0, 5, Loopback).use { silent ->
            val job = launch {
                client.withTunnel(config.copy(sshPort = silent.localPort), keyPair, null) {}
            }
            withContext(Dispatchers.IO) {
                silent.accept().use {
                    withTimeout(3.seconds) { job.cancelAndJoin() }
                }
            }
        }
    }

    @Test
    fun `port SSH yang tertutup dikenali`() = test {
        assertEquals(
            TunnelError.HostUnreachable,
            client.withTunnel(config.copy(sshPort = freePort()), keyPair, null) {},
        )
    }

    private suspend fun offeredHostKey(): HostKey =
        (client.withTunnel(config, keyPair, null) {} as TunnelError.HostKeyUnknown).offered

    private fun freePort(): Int = ServerSocket(0, 1, Loopback).use { it.localPort }

    private fun test(block: suspend CoroutineScope.() -> Unit) =
        runBlocking { withTimeout(20.seconds, block) }
}
