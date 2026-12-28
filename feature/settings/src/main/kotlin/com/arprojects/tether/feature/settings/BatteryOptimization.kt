package com.arprojects.tether.feature.settings

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import androidx.core.net.toUri

internal fun Context.isBatteryUnrestricted(): Boolean =
    getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)

/** Menampilkan dialog sistem; keputusannya tetap di user. */
// Tunnel harus hidup terus selama layar mati, yang memang kegunaan pengecualian ini.
@SuppressLint("BatteryLife")
internal fun Context.requestUnrestrictedBattery() = try {
    startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, "package:$packageName".toUri()))
} catch (_: ActivityNotFoundException) {
    openAppInfo()
}

internal fun Context.openAppInfo() = startActivity(
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()),
)
