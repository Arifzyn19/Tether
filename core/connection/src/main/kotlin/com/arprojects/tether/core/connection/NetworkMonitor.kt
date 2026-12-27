package com.arprojects.tether.core.connection

import android.net.ConnectivityManager
import android.net.Network
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

internal interface NetworkMonitor {
    /** Identitas jaringan default, atau `null` saat HP tidak punya jaringan. */
    val defaultNetwork: Flow<Long?>
}

internal class AndroidNetworkMonitor(private val connectivityManager: ConnectivityManager) : NetworkMonitor {

    override val defaultNetwork: Flow<Long?> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(network.networkHandle)
            }

            override fun onLost(network: Network) {
                trySend(null)
            }
        }
        // Callback tidak dipanggil sama sekali jika sejak awal tidak ada jaringan.
        trySend(connectivityManager.activeNetwork?.networkHandle)
        connectivityManager.registerDefaultNetworkCallback(callback)
        awaitClose { connectivityManager.unregisterNetworkCallback(callback) }
    }.conflate().distinctUntilChanged()
}
