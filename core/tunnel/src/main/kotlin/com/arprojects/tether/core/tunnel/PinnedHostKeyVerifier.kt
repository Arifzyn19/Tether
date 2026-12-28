package com.arprojects.tether.core.tunnel

import com.arprojects.tether.core.model.HostKey
import com.arprojects.tether.core.model.TunnelError
import java.security.PublicKey
import java.util.Base64
import net.schmizz.sshj.common.Buffer
import net.schmizz.sshj.common.KeyType
import net.schmizz.sshj.transport.verification.HostKeyVerifier

internal class PinnedHostKeyVerifier(private val approved: HostKey?) : HostKeyVerifier {

    /** Terisi jika server ditolak, karena sshj hanya melaporkan penolakan sebagai error transport umum. */
    @Volatile
    var rejection: TunnelError? = null
        private set

    override fun verify(hostname: String, port: Int, key: PublicKey): Boolean {
        val blob = Buffer.PlainBuffer().putPublicKey(key).compactData
        val offered = HostKey(KeyType.fromKey(key).toString(), Base64.getEncoder().encodeToString(blob))
        rejection = when (approved) {
            offered -> null
            null -> TunnelError.HostKeyUnknown(offered)
            else -> TunnelError.HostKeyChanged(approved, offered)
        }
        return rejection == null
    }

    // Server bisa punya beberapa host key. Tanpa ini, negosiasi jenis lain akan terbaca sebagai key yang berubah.
    override fun findExistingAlgorithms(hostname: String, port: Int): List<String> = listOfNotNull(approved?.type)
}
