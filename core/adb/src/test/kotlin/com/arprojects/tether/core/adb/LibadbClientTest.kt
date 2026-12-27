package com.arprojects.tether.core.adb

import com.arprojects.tether.core.data.AdbKeyStore
import com.arprojects.tether.core.model.AdbError
import java.net.ServerSocket
import java.security.KeyPairGenerator
import java.security.interfaces.RSAPrivateCrtKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibadbClientTest {

    private val keyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
    private val tcpPort = ServerSocket(0).use { it.localPort }
    private val discovery = FakeDiscovery()
    private val client = LibadbClient(
        keyStore = object : AdbKeyStore {
            override suspend fun getOrCreate() = keyPair.private as RSAPrivateCrtKey
        },
        discovery = discovery,
        tcpPort = tcpPort,
    )

    @Test
    fun `sertifikat memuat key yang sama dan tanda tangannya sah`() {
        val certificate = (keyPair.private as RSAPrivateCrtKey).toAdbIdentity().certificate
        assertEquals(keyPair.public, certificate.publicKey)
        certificate.verify(keyPair.public)
    }

    @Test
    fun `mengaktifkan lalu mematikan mode TCP`(): Unit = runBlocking {
        FakeAdbd(keyPair.public, tcpPort).use { adbd ->
            discovery.connectPort = flowOf(null, adbd.port)
            assertFalse(client.isTcpReady())
            assertNull(client.enableTcp())
            assertTrue(client.isTcpReady())
            assertNull(client.disableTcp())
            assertFalse(client.isTcpReady())
            assertEquals(listOf("tcpip:$tcpPort", "usb:"), adbd.requests)
        }
    }

    @Test
    fun `port TCP yang sudah aktif tidak menyentuh Debugging nirkabel`() = runBlocking {
        discovery.isAllowed = false
        FakeAdbd(trustedKey = null, tcpPort).use { adbd ->
            adbd.startTcp()
            assertNull(client.enableTcp())
            assertTrue(adbd.requests.isEmpty())
        }
    }

    @Test
    fun `key yang belum dikenal meminta pairing`() = runBlocking {
        FakeAdbd(trustedKey = null, tcpPort).use { adbd ->
            assertEquals(AdbError.PairingRequired, client.enableTcp(adbd.port))
            assertTrue(adbd.requests.isEmpty())
        }
    }

    @Test
    fun `mode TCP yang tidak mati dilaporkan`() = runBlocking {
        FakeAdbd(keyPair.public, tcpPort, obeys = false).use { adbd ->
            adbd.startTcp()
            assertEquals(AdbError.TcpStillOn, client.disableTcp())
        }
    }

    @Test
    fun `port manual yang tertutup`() = runBlocking {
        assertEquals(AdbError.Unreachable, client.enableTcp(connectPort = tcpPort))
    }

    @Test
    fun `tanpa izin jaringan lokal pencarian tidak dimulai`() = runBlocking {
        discovery.isAllowed = false
        assertEquals(AdbError.LocalNetworkDenied, client.enableTcp())
    }

    @Test
    fun `layanan yang tidak ditemukan`() = runBlocking {
        assertEquals(AdbError.ServiceNotFound, client.enableTcp())
    }
}

private class FakeDiscovery : AdbDiscovery {
    override var isAllowed = true
    override val pairingPort: Flow<Int?> = flowOf(null)
    override var connectPort: Flow<Int?> = MutableStateFlow(null)
}
