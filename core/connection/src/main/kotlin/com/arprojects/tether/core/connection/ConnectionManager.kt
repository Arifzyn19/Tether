package com.arprojects.tether.core.connection

import com.arprojects.tether.core.data.VpsStore
import com.arprojects.tether.core.model.ConnectionProblem
import com.arprojects.tether.core.model.ConnectionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch

/** Service yang menjaga proses tetap hidup selama tersambung, beserta notifikasinya. */
internal interface ForegroundHost {
    fun canShowNotification(): Boolean
    fun start()
}

internal class ConnectionManager(
    private val engine: ConnectionEngine,
    private val foregroundHost: ForegroundHost,
    private val scope: CoroutineScope,
    vpsStore: VpsStore,
    private val onStateChanged: (ConnectionState) -> Unit = {},
) : ConnectionController {

    private val lock = Any()
    private var job: Job? = null
    private val engineState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)

    /**
     * Berubah seketika di dalam [connect], sedangkan [state] menyusul. Service membaca yang ini agar tidak
     * berhenti karena melihat status lama saat baru dimulai.
     */
    val serviceState: StateFlow<ConnectionState> = engineState.asStateFlow()

    override val state: Flow<ConnectionState> = combine(vpsStore.profile, engineState) { profile, state ->
        if (state == ConnectionState.Disconnected && profile?.isVerified != true) {
            ConnectionState.NotConfigured
        } else {
            state
        }
    }.distinctUntilChanged().shareIn(scope, SharingStarted.Eagerly, replay = 1)

    override fun connect() {
        synchronized(lock) {
            if (job?.isActive == true) return
            // Tersambung tanpa notifikasi yang terlihat tidak diperbolehkan.
            if (!foregroundHost.canShowNotification()) {
                setState(ConnectionState.ActionRequired(ConnectionProblem.NotificationsDisabled))
                return
            }
            setState(ConnectionState.ConnectingVps)
            job = scope.launch { engine.run(::setState) }
        }
        foregroundHost.start()
    }

    override suspend fun disconnect() {
        val stopping = synchronized(lock) {
            setState(ConnectionState.Disconnected)
            job
        }
        stopping?.cancelAndJoin()
        synchronized(lock) {
            // Engine bisa sempat menulis status terakhir sebelum pembatalannya sampai.
            if (job === stopping) {
                job = null
                setState(ConnectionState.Disconnected)
            }
        }
    }

    private fun setState(state: ConnectionState) {
        if (engineState.getAndUpdate { state } != state) onStateChanged(state)
    }
}
