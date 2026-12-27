package com.arprojects.tether.core.connection

import android.content.Context
import android.net.ConnectivityManager
import android.os.SystemClock
import com.arprojects.tether.core.data.SshKeyStore
import com.arprojects.tether.core.data.VpsStore
import com.arprojects.tether.core.tunnel.TunnelClient
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@Module
@InstallIn(SingletonComponent::class)
internal object ConnectionModule {

    @Provides
    @Singleton
    fun notifications(@ApplicationContext context: Context) = ConnectionNotifications(context)

    @Provides
    @Singleton
    fun manager(
        @ApplicationContext context: Context,
        notifications: ConnectionNotifications,
        tunnelClient: TunnelClient,
        vpsStore: VpsStore,
        keyStore: SshKeyStore,
    ): ConnectionManager = ConnectionManager(
        engine = ConnectionEngine(
            tunnelClient = tunnelClient,
            vpsStore = vpsStore,
            keyStore = keyStore,
            networkMonitor = AndroidNetworkMonitor(context.getSystemService(ConnectivityManager::class.java)),
            backoff = Backoff(),
            elapsedMillis = SystemClock::elapsedRealtime,
        ),
        foregroundHost = object : ForegroundHost {
            override fun canShowNotification() = notifications.isStatusVisible()
            override fun start() {
                ConnectionService.start(context)
            }
        },
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        vpsStore = vpsStore,
    )

    @Provides
    fun controller(manager: ConnectionManager): ConnectionController = manager
}
