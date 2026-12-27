package com.arprojects.tether.core.connection

import android.annotation.SuppressLint
import android.content.Context
import android.os.PowerManager
import com.arprojects.tether.core.model.ConnectionState
import com.arprojects.tether.core.model.TunnelError

/**
 * Saat layar mati CPU bisa tidur, dan jeda keepalive maupun reconnect ikut berhenti. Tunnel yang putus tengah
 * malam baru pulih saat HP dipakai lagi.
 */
internal class CpuLock(context: Context) {

    private val lock = context.getSystemService(PowerManager::class.java)
        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tether:connection")
        .apply { setReferenceCounted(false) }

    // Tidak diberi batas waktu karena umurnya mengikuti service, yang notifikasinya selalu terlihat.
    @SuppressLint("WakelockTimeout")
    fun update(state: ConnectionState) {
        if (state.needsCpu) lock.acquire() else release()
    }

    fun release() {
        if (lock.isHeld) lock.release()
    }
}

/** Selama menunggu jaringan tidak ada yang dikerjakan, dan sistem membangunkan HP saat jaringan kembali. */
private val ConnectionState.needsCpu: Boolean
    get() = when (this) {
        ConnectionState.PreparingAdb,
        ConnectionState.ConnectingVps,
        is ConnectionState.Connected,
        -> true

        is ConnectionState.Reconnecting -> cause != TunnelError.NoNetwork

        ConnectionState.NotConfigured,
        ConnectionState.Disconnected,
        ConnectionState.WaitingForWifi,
        is ConnectionState.ActionRequired,
        -> false
    }
