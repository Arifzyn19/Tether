package com.arprojects.tether.core.adb

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

private const val PAIRING_SERVICE = "_adb-tls-pairing._tcp"
private const val CONNECT_SERVICE = "_adb-tls-connect._tcp"
private val ResolveTimeout = 5.seconds

/** Mencari port Debugging nirkabel milik HP ini. */
internal interface AdbDiscovery {
    val isAllowed: Boolean
    val pairingPort: Flow<Int?>
    val connectPort: Flow<Int?>
}

internal class NsdAdbDiscovery(private val context: Context) : AdbDiscovery {

    private val nsdManager = context.getSystemService(NsdManager::class.java)

    override val isAllowed: Boolean
        get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.CINNAMON_BUN ||
            context.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED

    override val pairingPort: Flow<Int?> = ownPort(PAIRING_SERVICE)
    override val connectPort: Flow<Int?> = ownPort(CONNECT_SERVICE)

    private fun ownPort(serviceType: String): Flow<Int?> = flow {
        emit(null)
        // Tanpa izin, Android 17 menampilkan pemilih perangkat milik sistem alih-alih gagal.
        if (!isAllowed) return@flow
        var ownName: String? = null
        // Resolve dilakukan satu per satu karena Android lama menolak yang bersamaan.
        services(serviceType).buffer(Channel.UNLIMITED).collect { event ->
            when (event) {
                is ServiceEvent.Found -> {
                    val service = withTimeoutOrNull(ResolveTimeout) { nsdManager.resolve(event.service) }
                    if (service != null && service.isOnThisPhone()) {
                        ownName = service.serviceName
                        emit(service.port)
                    }
                }

                is ServiceEvent.Lost -> if (event.name == ownName) {
                    ownName = null
                    emit(null)
                }
            }
        }
    }.distinctUntilChanged().flowOn(Dispatchers.IO)

    private fun services(serviceType: String): Flow<ServiceEvent> = callbackFlow {
        val listener = object : NsdManager.DiscoveryListener {
            override fun onServiceFound(service: NsdServiceInfo) {
                trySend(ServiceEvent.Found(service))
            }

            override fun onServiceLost(service: NsdServiceInfo) {
                trySend(ServiceEvent.Lost(service.serviceName))
            }

            override fun onDiscoveryStarted(serviceType: String) = Unit
            override fun onDiscoveryStopped(serviceType: String) = Unit
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        }
        nsdManager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
        awaitClose {
            try {
                nsdManager.stopServiceDiscovery(listener)
            } catch (_: IllegalArgumentException) {
                // Pencarian gagal dimulai, jadi listener-nya sudah dilepas sistem.
            }
        }
    }
}

private sealed interface ServiceEvent {
    class Found(val service: NsdServiceInfo) : ServiceEvent
    class Lost(val name: String) : ServiceEvent
}

// Penggantinya baru ada di Android 14, sedangkan yang ini berjalan di semua versi yang didukung.
@Suppress("DEPRECATION")
private suspend fun NsdManager.resolve(service: NsdServiceInfo): NsdServiceInfo? =
    suspendCancellableCoroutine { continuation ->
        resolveService(
            service,
            object : NsdManager.ResolveListener {
                override fun onServiceResolved(resolved: NsdServiceInfo) = continuation.resume(resolved)
                override fun onResolveFailed(failed: NsdServiceInfo, errorCode: Int) = continuation.resume(null)
            },
        )
    }

/** Perangkat lain di WiFi yang sama bisa menawarkan layanan yang sama. */
private fun NsdServiceInfo.isOnThisPhone(): Boolean {
    @Suppress("DEPRECATION")
    val address = host ?: return false
    return address.isLocal() && isPortInUse(port)
}

private fun InetAddress.isLocal(): Boolean = try {
    NetworkInterface.getByInetAddress(this) != null
} catch (_: IOException) {
    false
}

/** Catatan mDNS lama bisa masih beredar setelah adbd berganti port. */
private fun isPortInUse(port: Int): Boolean = try {
    ServerSocket().use { it.bind(InetSocketAddress("127.0.0.1", port)) }
    false
} catch (_: IOException) {
    true
}
