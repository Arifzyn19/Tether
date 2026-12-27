package com.arprojects.tether.core.connection

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.ServiceCompat

/** `false` jika sistem melarang memulai foreground service dari latar belakang. */
internal fun Service.showForeground(id: Int, notification: Notification): Boolean = try {
    ServiceCompat.startForeground(
        this,
        id,
        notification,
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        },
    )
    true
} catch (_: IllegalStateException) {
    false
}

internal fun Context.openAppIntent(): PendingIntent? =
    packageManager.getLaunchIntentForPackage(packageName)?.let {
        PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE)
    }
