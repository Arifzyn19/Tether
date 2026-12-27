package com.arprojects.tether.core.connection

import android.content.Context
import android.content.Intent
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val PROGRESS_NOTIFICATION_ID = 3

/** Menjaga proses tetap berjalan selama user berada di Pengaturan dan membaca kode pairing. */
@AndroidEntryPoint
class PairingService : LifecycleService() {

    @Inject
    internal lateinit var manager: PairingManager

    @Inject
    internal lateinit var notifications: PairingNotifications

    private var observer: Job? = null
    private var lastStartId = 0

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        lastStartId = startId
        // Setelah dibalas, notifikasi harus ditampilkan ulang agar indikator kirimnya berhenti.
        if (!showProgress(manager.state.value)) {
            manager.cancel()
            stopSelf()
            return START_NOT_STICKY
        }
        when (intent?.action) {
            ACTION_REPLY -> notifications.replyFrom(intent)?.let(manager::submitReply)
            ACTION_CANCEL -> manager.cancel()
            else -> notifications.clearResult()
        }
        observer?.cancel()
        observer = lifecycleScope.launch { observeState() }
        return START_NOT_STICKY
    }

    private suspend fun observeState() {
        manager.state.collect { state ->
            when (state) {
                is PairingState.WaitingForCode, PairingState.Working -> showProgress(state)

                PairingState.Idle, PairingState.NotificationsDisabled -> stop()

                PairingState.Ready, is PairingState.Failed -> {
                    notifications.showResult(state)
                    stop()
                }
            }
        }
    }

    private fun showProgress(state: PairingState): Boolean =
        showForeground(PROGRESS_NOTIFICATION_ID, notifications.progress(state))

    private fun stop() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelfResult(lastStartId)
    }

    internal companion object {
        const val ACTION_START = "com.arprojects.tether.PAIRING_START"
        const val ACTION_REPLY = "com.arprojects.tether.PAIRING_REPLY"
        const val ACTION_CANCEL = "com.arprojects.tether.PAIRING_CANCEL"

        fun start(context: Context) = ContextCompat.startForegroundService(
            context,
            Intent(context, PairingService::class.java).setAction(ACTION_START),
        )
    }
}
