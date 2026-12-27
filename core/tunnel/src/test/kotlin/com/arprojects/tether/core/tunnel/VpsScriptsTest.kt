package com.arprojects.tether.core.tunnel

import com.arprojects.tether.core.model.VpsConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VpsScriptsTest {

    private val script = vpsInstallScript(
        VpsConfig("vps.example.com", 22, "tether", 15555),
        "ssh-ed25519 AAAA",
    )

    @Test
    fun `key dibatasi ke satu port loopback`() = assertTrue(
        script.contains(
            "'restrict,port-forwarding,permitlisten=\"127.0.0.1:15555\",permitopen=\"none.invalid:1\" " +
                "ssh-ed25519 AAAA tether-android'",
        ),
    )

    @Test
    fun `tidak pernah membuka ke semua antarmuka`() = assertFalse(script.contains("0.0.0.0"))

    @Test
    fun `akhir heredoc berada di awal baris`() = assertEquals("TETHER", script.lines().last())
}
