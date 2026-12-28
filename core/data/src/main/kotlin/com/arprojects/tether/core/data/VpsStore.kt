package com.arprojects.tether.core.data

import com.arprojects.tether.core.model.HostKey
import com.arprojects.tether.core.model.VpsConfig
import com.arprojects.tether.core.model.VpsProfile
import kotlinx.coroutines.flow.Flow

interface VpsStore {
    val profile: Flow<VpsProfile?>

    /** Persetujuan host key gugur jika server-nya berganti, dan config yang berubah harus dites ulang. */
    suspend fun saveConfig(config: VpsConfig)
    suspend fun approveHostKey(hostKey: HostKey)
    suspend fun markVerified()
    suspend fun clear()
}
