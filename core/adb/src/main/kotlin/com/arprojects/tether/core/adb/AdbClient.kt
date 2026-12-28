package com.arprojects.tether.core.adb

import com.arprojects.tether.core.model.AdbError
import kotlinx.coroutines.flow.Flow

const val ADB_TCP_PORT = 5555

/** Klien ADB untuk HP ini sendiri. Fungsi yang mengembalikan [AdbError] berhasil jika hasilnya `null`. */
interface AdbClient {
    /** Port pairing HP ini, atau `null` selama dialog kodenya tidak terbuka. */
    val pairingPort: Flow<Int?>

    suspend fun isTcpReady(): Boolean

    suspend fun pair(port: Int, code: String): AdbError?

    /** [connectPort] hanya perlu diisi jika Debugging nirkabel tidak ditemukan otomatis. */
    suspend fun enableTcp(connectPort: Int? = null): AdbError?

    suspend fun disableTcp(): AdbError?

    /** Izin untuk menyalakan ulang Debugging nirkabel sudah diberikan, sehingga [enableTcp] melakukannya sendiri. */
    val canRestoreWirelessDebugging: Boolean

    /** Memberi izin di atas ke aplikasi ini lewat ADB. Hanya dipanggil setelah user menyetujuinya. */
    suspend fun grantRestoreWirelessDebugging(): AdbError?
}
