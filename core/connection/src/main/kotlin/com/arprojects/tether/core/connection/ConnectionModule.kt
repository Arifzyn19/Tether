package com.arprojects.tether.core.connection

import android.content.Context
import android.net.ConnectivityManager
import android.os.SystemClock
import com.arprojects.tether.core.adb.AdbClient
import com.arprojects.tether.core.data.ConnectionLog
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
        adb: AdbClient,
        log: ConnectionLog,
    ): ConnectionManager = ConnectionManager(
        engine = ConnectionEngine(
            adb = adb,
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
        onStateChanged = { state ->
            log.add(listOfNotNull(context.getString(state.titleRes), state.detail(context)).joinToString(": "))
        },
    )

    @Provides
    fun controller(manager: ConnectionManager): ConnectionController = manager

    @Provides
    @Singleton
    fun pairingNotifications(@ApplicationContext context: Context) = PairingNotifications(context)

    @Provides
    @Singleton
    fun pairingManager(
        @ApplicationContext context: Context,
        notifications: PairingNotifications,
        adb: AdbClient,
    ): PairingManager = PairingManager(
        adb = adb,
        foregroundHost = object : ForegroundHost {
            override fun canShowNotification() = notifications.isVisible()
            override fun start() {
                PairingService.start(context)
            }
        },
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    )

    @Provides
    fun adbSetupController(manager: PairingManager): AdbSetupController = manager
}
