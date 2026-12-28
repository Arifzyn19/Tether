package com.arprojects.tether.core.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@Module
@InstallIn(SingletonComponent::class)
internal object DataModule {

    @Provides
    @Singleton
    fun vpsStore(@ApplicationContext context: Context): VpsStore =
        DataStoreVpsStore(PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("vps") })

    @Provides
    @Singleton
    fun sshKeyStore(@ApplicationContext context: Context): SshKeyStore =
        EncryptedSshKeyStore(File(context.noBackupFilesDir, "ssh_key"))

    @Provides
    @Singleton
    fun adbKeyStore(@ApplicationContext context: Context): AdbKeyStore =
        EncryptedAdbKeyStore(File(context.noBackupFilesDir, "adb_key"))

    @Provides
    @Singleton
    fun autoStartStore(@ApplicationContext context: Context): AutoStartStore =
        DataStoreAutoStartStore(PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") })

    @Provides
    @Singleton
    fun connectionLog(@ApplicationContext context: Context): ConnectionLog = FileConnectionLog(
        file = File(context.noBackupFilesDir, "connection_log"),
        now = System::currentTimeMillis,
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    )
}
