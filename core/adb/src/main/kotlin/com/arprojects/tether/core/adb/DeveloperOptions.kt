package com.arprojects.tether.core.adb

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings

/** Saat WiFi lepas, Android mematikan Debugging nirkabel. Hanya Debugging USB yang menjaga adbd tetap hidup. */
fun Context.isUsbDebuggingEnabled(): Boolean =
    Settings.Global.getInt(contentResolver, Settings.Global.ADB_ENABLED, 0) == 1

/** Jika opsi pengembang belum aktif, membuka Tentang ponsel, tempat user mengaktifkannya. */
fun Context.openDeveloperOptions() {
    val isEnabled = Settings.Global.getInt(contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
    val action = if (isEnabled) {
        Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
    } else {
        Settings.ACTION_DEVICE_INFO_SETTINGS
    }
    try {
        startActivity(Intent(action).inOwnTask())
    } catch (_: ActivityNotFoundException) {
        startActivity(Intent(Settings.ACTION_SETTINGS).inOwnTask())
    }
}

/** Tanpa ini Pengaturan menumpuk di atas Tether, dan mengetuk notifikasi hanya menampilkan Pengaturan lagi. */
private fun Intent.inOwnTask() = addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
