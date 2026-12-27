package com.arprojects.tether.core.tunnel

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private const val ADB_TCP_PORT = 5555

@Module
@InstallIn(SingletonComponent::class)
internal object TunnelModule {

    @Provides
    @Singleton
    fun tunnelClient(): TunnelClient = SshjTunnelClient(phonePort = ADB_TCP_PORT)
}
