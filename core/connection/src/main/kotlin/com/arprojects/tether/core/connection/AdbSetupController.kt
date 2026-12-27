package com.arprojects.tether.core.connection

import com.arprojects.tether.core.model.AdbError
import kotlinx.coroutines.flow.StateFlow

sealed interface PairingState {
    data object Idle : PairingState

    /**
     * [port] `null` selama dialog kode belum ditemukan. [attempt] membedakan percobaan yang gagal dengan cara
     * sama, agar notifikasinya tetap diperbarui.
     */
    data class WaitingForCode(
        val port: Int? = null,
        val notice: PairingNotice? = null,
        val attempt: Int = 0,
    ) : PairingState

    data object Working : PairingState
    data object Ready : PairingState

    /** Pairing sudah beres atau dilewati, tetapi mode TCP gagal diaktifkan. */
    data class Failed(val error: AdbError) : PairingState
    data object NotificationsDisabled : PairingState
}

enum class PairingNotice { InvalidReply, PortNeeded, Rejected, Unreachable }

interface AdbSetupController {
    val state: StateFlow<PairingState>

    /** Kode dibalas lewat notifikasi, karena dialognya tertutup begitu user pindah aplikasi. */
    fun startPairing()

    /** Untuk HP yang sudah pernah dipasangkan. */
    fun activate(connectPort: Int? = null)

    fun cancel()
}
