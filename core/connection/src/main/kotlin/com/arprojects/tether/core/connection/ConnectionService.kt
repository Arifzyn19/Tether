package com.arprojects.tether.core.connection

import android.content.Context
import android.content.Intent
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.arprojects.tether.core.data.ConnectionLog
import com.arprojects.tether.core.model.ConnectionState
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val STATUS_NOTIFICATION_ID = 1

@AndroidEntryPoint
class ConnectionService : LifecycleService() {

    @Inject
    internal lateinit var manager: ConnectionManager

    @Inject
    internal lateinit var notifications: ConnectionNotifications

    @Inject
    internal lateinit var log: ConnectionLog

    private val cpuLock by lazy { CpuLock(this) }
    private var observer: Job? = null
    private var lastStartId = 0

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        lastStartId = startId
        // Wajib dipanggil di setiap start, juga saat service sebentar lagi berhenti.
        if (!showStatus(manager.serviceState.value)) {
            stopSelf()
            return START_NOT_STICKY
        }
        when (intent?.action) {
            ACTION_DISCONNECT -> lifecycleScope.launch { manager.disconnect() }
            // Tanpa intent berarti sistem menghidupkan ulang service setelah proses dimatikan.
            null -> {
                log.add(getString(R.string.connection_log_restarted))
                manager.connect()
            }
        }
        observer?.cancel()
        observer = lifecycleScope.launch { observeState() }
        return START_STICKY
    }

    override fun onDestroy() {
        cpuLock.release()
        super.onDestroy()
    }

    private suspend fun observeState() {
        notifications.clearProblem()
        manager.serviceState.collect { state ->
            cpuLock.update(state)
            when (state) {
                ConnectionState.NotConfigured, ConnectionState.Disconnected -> stop()

                is ConnectionState.ActionRequired -> {
                    notifications.showProblem(state.problem)
                    stop()
                }

                ConnectionState.WaitingForWifi,
                ConnectionState.PreparingAdb,
                ConnectionState.ConnectingVps,
                is ConnectionState.Connected,
                is ConnectionState.Reconnecting,
                -> showStatus(state)
            }
        }
    }

    private fun showStatus(state: ConnectionState): Boolean =
        showForeground(STATUS_NOTIFICATION_ID, notifications.status(state))

    private fun stop() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        // Start yang masih antre membatalkan penghentian ini, lalu dinilai ulang di onStartCommand.
        stopSelfResult(lastStartId)
    }

    internal companion object {
        const val ACTION_SHOW = "com.arprojects.tether.SHOW"
        const val ACTION_DISCONNECT = "com.arprojects.tether.DISCONNECT"

        fun start(context: Context) = ContextCompat.startForegroundService(
            context,
            Intent(context, ConnectionService::class.java).setAction(ACTION_SHOW),
        )
    }
}
