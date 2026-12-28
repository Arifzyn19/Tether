package com.arprojects.tether.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VpsConfigValidationTest {

    @Test
    fun `spasi di tepi dibuang`() = assertEquals(
        VpsFormResult.Valid(VpsConfig("vps.example.com", 22, "tether", 15555)),
        validateVpsForm(" vps.example.com ", " 22 ", " tether ", 15555),
    )

    @Test
    fun `host yang sah diterima`() {
        for (host in listOf("203.0.113.7", "2001:db8::1", "::1", "vps", "my-vps.example.com")) {
            assertEquals(host, emptySet<VpsField>(), invalidFields(host = host))
        }
    }

    @Test
    fun `host yang rusak ditolak`() {
        for (host in listOf("", "203.0.113", "203.0.113.256", "vps..com", "-vps.com", "http://vps.com", "a b", "vps;id")) {
            assertEquals(host, setOf(VpsField.Host), invalidFields(host = host))
        }
    }

    @Test
    fun `port di luar rentang ditolak`() {
        for (port in listOf("", "0", "65536", "-1", "+22", "abc", "99999999999")) {
            assertEquals(port, setOf(VpsField.SshPort), invalidFields(port = port))
        }
    }

    @Test
    fun `username yang bisa menyisipkan perintah ditolak`() {
        for (name in listOf("", "a b", "a'b", "\$(id)", "a;id", "Root", "a\nb", "-rf")) {
            assertEquals(name, setOf(VpsField.Username), invalidFields(username = name))
        }
    }

    @Test
    fun `port remote harus di atas port istimewa`() {
        assertNull(parseRemotePort("1023"))
        assertEquals(1024, parseRemotePort("1024"))
        assertEquals(65535, parseRemotePort("65535"))
        assertNull(parseRemotePort("65536"))
    }

    @Test
    fun `semua isian yang salah dilaporkan sekaligus`() =
        assertEquals(VpsField.entries.toSet(), invalidFields(host = "", port = "", username = ""))

    @Test
    fun `batas panjang host dan username`() {
        assertEquals(emptySet<VpsField>(), invalidFields(host = "a".repeat(63), username = "a".repeat(32)))
        assertEquals(
            setOf(VpsField.Host, VpsField.Username),
            invalidFields(host = "a".repeat(64), username = "a".repeat(33)),
        )
    }

    @Test
    fun `alamat hanya menampilkan port yang tidak bawaan`() {
        assertEquals("tether@vps", VpsConfig("vps", 22, "tether").address)
        assertEquals("tether@vps:2222", VpsConfig("vps", 2222, "tether").address)
    }

    @Test
    fun `perintah adb memakai loopback dan port remote`() =
        assertEquals("adb connect 127.0.0.1:20000", VpsConfig("vps", 22, "tether", 20000).adbCommand)

    private fun invalidFields(
        host: String = "vps.example.com",
        port: String = "22",
        username: String = "tether",
    ): Set<VpsField> = when (val result = validateVpsForm(host, port, username, DEFAULT_REMOTE_PORT)) {
        is VpsFormResult.Valid -> emptySet()
        is VpsFormResult.Invalid -> result.fields
    }
}
