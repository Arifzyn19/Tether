package com.arprojects.tether.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Pilihan menyambung sendiri setelah HP menyala. Mati sampai user menyalakannya. */
interface AutoStartStore {
    val isEnabled: Flow<Boolean>
    suspend fun setEnabled(enabled: Boolean)
}

internal class DataStoreAutoStartStore(private val dataStore: DataStore<Preferences>) : AutoStartStore {

    override val isEnabled: Flow<Boolean> = dataStore.data.map { it[AutoStart] ?: false }.distinctUntilChanged()

    override suspend fun setEnabled(enabled: Boolean) {
        dataStore.edit { it[AutoStart] = enabled }
    }

    private companion object {
        val AutoStart = booleanPreferencesKey("auto_start")
    }
}
