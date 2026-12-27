package com.arprojects.tether.core.connection

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

internal interface NetworkMonitor {
    /** Identitas jaringan default, atau `null` saat HP tidak punya jaringan. */
    val defaultNetwork: Flow<Long?>

    /** Terpisah dari jaringan default, yang bisa berupa VPN atau data seluler walau WiFi tersambung. */
    val isOnWifi: Flow<Boolean>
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

    override val isOnWifi: Flow<Boolean> = callbackFlow {
        val networks = mutableSetOf<Network>()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                networks += network
                trySend(true)
            }

            override fun onLost(network: Network) {
                networks -= network
                trySend(networks.isNotEmpty())
            }
        }
        trySend(false)
        val wifi = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()
        connectivityManager.registerNetworkCallback(wifi, callback)
        awaitClose { connectivityManager.unregisterNetworkCallback(callback) }
    }.conflate().distinctUntilChanged()
}
