package com.arprojects.tether.core.tunnel

import com.arprojects.tether.core.model.HostKey
import com.arprojects.tether.core.model.SshKeyPair
import com.arprojects.tether.core.model.TunnelError
import com.arprojects.tether.core.model.VpsConfig

interface TunnelClient {
    /**
     * Menjalankan [block] selama port remote di VPS diteruskan ke HP ini, lalu menutup tunnel.
     *
     * Mengembalikan `null` jika [block] selesai sendiri, atau penyebabnya jika tunnel gagal dibuka atau
     * terputus. [approvedHostKey] `null` menghasilkan [TunnelError.HostKeyUnknown], tidak pernah diterima diam-diam.
     */
    suspend fun withTunnel(
        config: VpsConfig,
        keyPair: SshKeyPair,
        approvedHostKey: HostKey?,
        block: suspend () -> Unit,
    ): TunnelError?
}
