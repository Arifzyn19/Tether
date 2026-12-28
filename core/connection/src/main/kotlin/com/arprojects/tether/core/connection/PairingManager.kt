package com.arprojects.tether.core.connection

import com.arprojects.tether.core.adb.AdbClient
import com.arprojects.tether.core.model.AdbError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal class PairingManager(
    private val adb: AdbClient,
    private val foregroundHost: ForegroundHost,
    private val scope: CoroutineScope,
) : AdbSetupController {

    private val lock = Any()
    private var job: Job? = null
    private val replies = Channel<String>(Channel.CONFLATED)
    private val _state = MutableStateFlow<PairingState>(PairingState.Idle)
    override val state: StateFlow<PairingState> = _state.asStateFlow()

    override fun startPairing() {
        if (!foregroundHost.canShowNotification()) {
            replaceJob { _state.value = PairingState.NotificationsDisabled }
            return
        }
        // Service menilai status saat dimulai, jadi status ini harus sudah terpasang.
        _state.value = PairingState.WaitingForCode()
        replaceJob {
            replies.tryReceive()
            pair()
            activateTcp(connectPort = null)
        }
        foregroundHost.start()
    }

    override fun activate(connectPort: Int?) = replaceJob { activateTcp(connectPort) }

    override fun cancel() = replaceJob { _state.value = PairingState.Idle }

    fun submitReply(text: String) {
        replies.trySend(text)
    }

    /** Menunggu pekerjaan lama selesai dulu agar tidak menimpa status yang baru. */
    private fun replaceJob(block: suspend () -> Unit) {
        synchronized(lock) {
            val previous = job
            job = scope.launch {
                previous?.cancelAndJoin()
                block()
            }
        }
    }

    private suspend fun activateTcp(connectPort: Int?) {
        _state.value = PairingState.Working
        _state.value = adb.enableTcp(connectPort)?.let(PairingState::Failed) ?: PairingState.Ready
    }

    private suspend fun pair() = coroutineScope {
        val port = adb.pairingPort.stateIn(this, SharingStarted.Eagerly, initialValue = null)
        var notice: PairingNotice? = null
        var attempt = 0
        do {
            notice = tryReply(awaitReply(port, notice, attempt++), port.value)
        } while (notice != null)
        coroutineContext.cancelChildren()
    }

    private suspend fun awaitReply(port: StateFlow<Int?>, notice: PairingNotice?, attempt: Int): String =
        coroutineScope {
            val display = launch {
                port.collect { _state.value = PairingState.WaitingForCode(it, notice, attempt) }
            }
            replies.receive().also { display.cancelAndJoin() }
        }

    private suspend fun tryReply(text: String, discoveredPort: Int?): PairingNotice? {
        val reply = parsePairingReply(text) ?: return PairingNotice.InvalidReply
        val port = reply.port ?: discoveredPort ?: return PairingNotice.PortNeeded
        _state.value = PairingState.Working
        return when (adb.pair(port, reply.code)) {
            null -> null
            AdbError.Unreachable -> PairingNotice.Unreachable
            else -> PairingNotice.Rejected
        }
    }
}
