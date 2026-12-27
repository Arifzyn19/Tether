package com.arprojects.tether.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.arprojects.tether.core.model.DEFAULT_REMOTE_PORT
import com.arprojects.tether.core.model.DEFAULT_SSH_PORT
import com.arprojects.tether.core.model.HostKey
import com.arprojects.tether.core.model.VpsConfig
import com.arprojects.tether.core.model.VpsProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class DataStoreVpsStore(private val dataStore: DataStore<Preferences>) : VpsStore {

    override val profile: Flow<VpsProfile?> = dataStore.data.map { it.toProfile() }.distinctUntilChanged()

    override suspend fun saveConfig(config: VpsConfig) {
        dataStore.edit { preferences ->
            val previous = preferences.toProfile()?.config
            if (previous == config) return@edit
            if (previous?.host != config.host || previous.sshPort != config.sshPort) {
                preferences.remove(HostKeyType)
                preferences.remove(HostKeyEncoded)
            }
            preferences[Host] = config.host
            preferences[SshPort] = config.sshPort
            preferences[Username] = config.username
            preferences[RemotePort] = config.remotePort
            preferences[Verified] = false
        }
    }

    override suspend fun approveHostKey(hostKey: HostKey) {
        dataStore.edit { preferences ->
            preferences[HostKeyType] = hostKey.type
            preferences[HostKeyEncoded] = hostKey.encoded
        }
    }

    override suspend fun markVerified() {
        dataStore.edit { it[Verified] = true }
    }

    override suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private fun Preferences.toProfile(): VpsProfile? {
        val host = this[Host] ?: return null
        val username = this[Username] ?: return null
        val hostKeyType = this[HostKeyType]
        val hostKeyEncoded = this[HostKeyEncoded]
        return VpsProfile(
            config = VpsConfig(
                host = host,
                sshPort = this[SshPort] ?: DEFAULT_SSH_PORT,
                username = username,
                remotePort = this[RemotePort] ?: DEFAULT_REMOTE_PORT,
            ),
            approvedHostKey = if (hostKeyType != null && hostKeyEncoded != null) {
                HostKey(hostKeyType, hostKeyEncoded)
            } else {
                null
            },
            isVerified = this[Verified] ?: false,
        )
    }

    private companion object {
        val Host = stringPreferencesKey("host")
        val SshPort = intPreferencesKey("ssh_port")
        val Username = stringPreferencesKey("username")
        val RemotePort = intPreferencesKey("remote_port")
        val HostKeyType = stringPreferencesKey("host_key_type")
        val HostKeyEncoded = stringPreferencesKey("host_key")
        val Verified = booleanPreferencesKey("verified")
    }
}
