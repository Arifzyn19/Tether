package com.arprojects.tether.core.tunnel

import com.arprojects.tether.core.model.VpsConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VpsScriptsTest {

    private val config = VpsConfig("vps.example.com", 22, "tether", 15555)
    private val install = vpsInstallScript(config, "ssh-ed25519 AAAA")
    private val remove = vpsRemoveScript(config)

    @Test
    fun `key dibatasi ke satu port loopback`() = assertTrue(
        install.contains(
            "'restrict,port-forwarding,permitlisten=\"127.0.0.1:15555\",permitopen=\"none.invalid:1\" " +
                "ssh-ed25519 AAAA tether-android'",
        ),
    )

    @Test
    fun `akun dan port mengikuti config`() {
        val script = vpsInstallScript(config.copy(username = "hp_kerja", remotePort = 20000), "ssh-ed25519 AAAA")
        assertTrue(script.lines().contains("user='hp_kerja'"))
        assertTrue(script.contains("permitlisten=\"127.0.0.1:20000\""))
        assertFalse(script.contains("15555"))
    }

    @Test
    fun `tidak pernah membuka ke semua antarmuka`() {
        assertFalse(install.contains("0.0.0.0"))
        assertTrue(install.lines().contains("    GatewayPorts no"))
        assertFalse(install.contains("GatewayPorts yes"))
    }

    @Test
    fun `setelan SSH hanya berlaku untuk akun Tether`() {
        val lines = install.lines()
        val match = lines.indexOf("Match User \$user")
        val end = lines.indexOf("Match all")
        for (option in listOf("GatewayPorts", "ClientAliveInterval", "ClientAliveCountMax")) {
            val index = lines.indexOfFirst { it.trimStart().startsWith("$option ") }
            assertTrue(option, index in match + 1..<end)
        }
    }

    @Test
    fun `akun baru dibuat tanpa shell dan tanpa password`() =
        assertTrue(install.contains("useradd -m -s /usr/sbin/nologin -p '*'"))

    @Test
    fun `pasang ulang mengganti key lama`() {
        val lines = install.lines()
        val delete = lines.indexOfFirst { "/ tether-android\$/d" in it }
        val append = lines.indexOfFirst { ">> \"\$keys\"" in it }
        assertTrue(delete in 0..<append)
    }

    @Test
    fun `pencabutan hanya menyentuh milik Tether`() {
        assertTrue(remove.contains("getent passwd 'tether'"))
        assertTrue(remove.contains("sed -i '/ tether-android\$/d' \"\$home/.ssh/authorized_keys\""))
        assertEquals(
            listOf("rm -f /etc/ssh/sshd_config.d/tether.conf"),
            remove.lines().filter { it.trimStart().startsWith("rm ") },
        )
    }

    @Test
    fun `heredoc dibuka dengan kutip dan ditutup di awal baris`() {
        for (script in listOf(install, remove)) {
            assertTrue(script.lines().first().endsWith("<<'TETHER'"))
            assertEquals("TETHER", script.lines().last())
        }
    }
}
