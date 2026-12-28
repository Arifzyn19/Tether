package com.arprojects.tether.core.adb

import android.content.Context
import com.arprojects.tether.core.data.AdbKeyStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object AdbModule {

    @Provides
    @Singleton
    fun adbClient(@ApplicationContext context: Context, keyStore: AdbKeyStore): AdbClient =
        LibadbClient(keyStore, NsdAdbDiscovery(context), SettingsWirelessDebugging(context))
}
