package com.arprojects.tether.core.connection

import com.arprojects.tether.core.model.ConnectionState
import kotlinx.coroutines.flow.Flow

/** Satu-satunya sumber status koneksi untuk UI dan notifikasi. */
interface ConnectionController {
    val state: Flow<ConnectionState>

    fun connect()

    /** Kembali setelah tunnel benar-benar tertutup. */
    suspend fun disconnect()
}
