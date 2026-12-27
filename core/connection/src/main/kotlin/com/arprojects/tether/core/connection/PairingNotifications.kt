package com.arprojects.tether.core.connection

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import kotlin.time.Duration.Companion.minutes

private const val PAIRING_CHANNEL = "pairing"
private const val RESULT_NOTIFICATION_ID = 4
private const val REPLY_KEY = "reply"
private val ResultTimeout = 2.minutes

internal class PairingNotifications(private val context: Context) {

    private val manager = context.getSystemService(NotificationManager::class.java)

    init {
        // Muncul sebagai heads-up agar kolom balasannya terlihat di atas dialog kode.
        manager.createNotificationChannel(
            NotificationChannel(
                PAIRING_CHANNEL,
                context.getString(R.string.pairing_channel),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply { setShowBadge(false) },
        )
    }

    fun isVisible(): Boolean = manager.areNotificationsEnabled() &&
        manager.getNotificationChannel(PAIRING_CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE

    fun progress(state: PairingState): Notification {
        val waiting = state as? PairingState.WaitingForCode
        val builder = builder(
            title = if (waiting == null) R.string.pairing_working_title else R.string.pairing_waiting_title,
            text = waiting?.messageRes,
        )
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        if (waiting != null) builder.addAction(replyAction(waiting))
        return builder
            .addAction(
                0,
                context.getString(R.string.pairing_cancel),
                serviceIntent(PairingService.ACTION_CANCEL, PendingIntent.FLAG_IMMUTABLE),
            )
            .build()
    }

    fun showResult(state: PairingState) {
        val notification = when (state) {
            PairingState.Ready -> builder(R.string.pairing_ready_title, R.string.pairing_ready_body)
            is PairingState.Failed -> builder(R.string.pairing_failed_title, state.error.messageRes)
            else -> return
        }
        manager.notify(
            RESULT_NOTIFICATION_ID,
            notification.setAutoCancel(true).setTimeoutAfter(ResultTimeout.inWholeMilliseconds).build(),
        )
    }

    fun clearResult() = manager.cancel(RESULT_NOTIFICATION_ID)

    fun replyFrom(intent: Intent): String? =
        RemoteInput.getResultsFromIntent(intent)?.getCharSequence(REPLY_KEY)?.toString()

    private fun builder(@StringRes title: Int, @StringRes text: Int?): NotificationCompat.Builder {
        val body = text?.let(context::getString)
        return NotificationCompat.Builder(context, PAIRING_CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(title))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setShowWhen(false)
            .setContentIntent(context.openAppIntent())
    }

    private fun replyAction(state: PairingState.WaitingForCode): NotificationCompat.Action {
        val hint = if (state.port == null) R.string.pairing_reply_port_and_code else R.string.pairing_reply_code
        return NotificationCompat.Action.Builder(
            0,
            context.getString(R.string.pairing_reply),
            // Sistem menaruh teks balasan ke dalam intent ini, jadi harus mutable.
            serviceIntent(PairingService.ACTION_REPLY, PendingIntent.FLAG_MUTABLE),
        )
            .addRemoteInput(RemoteInput.Builder(REPLY_KEY).setLabel(context.getString(hint)).build())
            .setAllowGeneratedReplies(false)
            .build()
    }

    private fun serviceIntent(action: String, mutability: Int): PendingIntent = PendingIntent.getService(
        context,
        0,
        Intent(context, PairingService::class.java).setAction(action),
        mutability or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
