package com.arprojects.tether.core.connection

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.arprojects.tether.core.model.ConnectionProblem
import com.arprojects.tether.core.model.ConnectionState

private const val STATUS_CHANNEL = "status"
private const val PROBLEM_CHANNEL = "problem"
private const val PROBLEM_NOTIFICATION_ID = 2

internal class ConnectionNotifications(private val context: Context) {

    private val manager = context.getSystemService(NotificationManager::class.java)

    init {
        manager.createNotificationChannels(
            listOf(
                channel(STATUS_CHANNEL, R.string.connection_channel_status, NotificationManager.IMPORTANCE_LOW),
                channel(PROBLEM_CHANNEL, R.string.connection_channel_problem, NotificationManager.IMPORTANCE_DEFAULT),
            ),
        )
    }

    /** Notifikasi mati, atau channel statusnya dimatikan sendiri oleh user. */
    fun isStatusVisible(): Boolean = manager.areNotificationsEnabled() &&
        manager.getNotificationChannel(STATUS_CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE

    fun status(state: ConnectionState): Notification = NotificationCompat.Builder(context, STATUS_CHANNEL)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(context.getString(state.titleRes))
        .setContentText((state as? ConnectionState.Reconnecting)?.cause?.message(context))
        .setContentIntent(openApp())
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setShowWhen(false)
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        // Sejak Android 14 notifikasi foreground service bisa digeser hilang, padahal harus selalu terlihat.
        .setDeleteIntent(serviceIntent(ConnectionService.ACTION_SHOW))
        .addAction(
            0,
            context.getString(R.string.connection_notification_disconnect),
            serviceIntent(ConnectionService.ACTION_DISCONNECT),
        )
        .build()

    fun showProblem(problem: ConnectionProblem) {
        val notification = NotificationCompat.Builder(context, PROBLEM_CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.connection_action_required))
            .setContentText(context.getString(problem.messageRes))
            .setContentIntent(openApp())
            .setAutoCancel(true)
            .build()
        manager.notify(PROBLEM_NOTIFICATION_ID, notification)
    }

    fun clearProblem() = manager.cancel(PROBLEM_NOTIFICATION_ID)

    private fun channel(id: String, nameRes: Int, importance: Int) =
        NotificationChannel(id, context.getString(nameRes), importance).apply { setShowBadge(false) }

    private fun openApp(): PendingIntent? =
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE)
        }

    private fun serviceIntent(action: String): PendingIntent = PendingIntent.getService(
        context,
        0,
        Intent(context, ConnectionService::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE,
    )
}
