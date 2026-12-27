package com.arprojects.tether.core.adb

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings

/** Nama setelannya tidak dibuka di SDK, tetapi sama di semua versi yang didukung. */
private const val ADB_WIFI_ENABLED = "adb_wifi_enabled"

/** Sakelar Debugging nirkabel, yang selalu dimatikan Android setelah HP restart. */
internal interface WirelessDebugging {
    /** Perintah shell yang memberi izin ini. Hanya dijalankan setelah user menyetujuinya. */
    val grantCommand: String
    val canTurnOn: Boolean

    /**
     * `true` jika baru saja dinyalakan. Di WiFi yang belum dipercaya, sistem mematikannya lagi dan menampilkan
     * popup persetujuan ke user.
     */
    fun turnOn(): Boolean
}

internal class SettingsWirelessDebugging(private val context: Context) : WirelessDebugging {

    override val grantCommand = "pm grant ${context.packageName} ${Manifest.permission.WRITE_SECURE_SETTINGS}"

    override val canTurnOn: Boolean
        get() = context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED

    override fun turnOn(): Boolean {
        if (!canTurnOn || Settings.Global.getInt(context.contentResolver, ADB_WIFI_ENABLED, 0) == 1) return false
        return try {
            Settings.Global.putInt(context.contentResolver, ADB_WIFI_ENABLED, 1)
        } catch (_: SecurityException) {
            // Izin bisa dicabut di antara dua baris di atas; user diarahkan ke langkah manual.
            false
        }
    }
}
