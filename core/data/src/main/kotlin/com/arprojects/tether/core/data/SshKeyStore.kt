package com.arprojects.tether.core.data

import com.arprojects.tether.core.model.SshKeyPair

interface SshKeyStore {
    /** `null` jika key belum dibuat atau tidak bisa didekripsi lagi. */
    suspend fun load(): SshKeyPair?
    suspend fun getOrCreate(): SshKeyPair
    suspend fun delete()
}
