package com.arprojects.tether.feature.home

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arprojects.tether.core.connection.ConnectionController
import com.arprojects.tether.core.data.VpsStore
import com.arprojects.tether.core.model.ConnectionState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val controller: ConnectionController,
    vpsStore: VpsStore,
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    private val connection: Flow<Pair<ConnectionState, Duration>> = controller.state.flatMapLatest { state ->
        if (state is ConnectionState.Connected) {
            connectedDuration(state.sinceMillis).map { state to it }
        } else {
            flowOf(state to Duration.ZERO)
        }
    }

    val state: StateFlow<HomeUiState> = combine(connection, vpsStore.profile) { (connection, duration), profile ->
        HomeUiState(
            connection = connection,
            vpsAddress = profile?.config?.address,
            connectedFor = duration,
            adbCommand = profile?.config?.adbCommand,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun connect() = controller.connect()

    fun disconnect() {
        viewModelScope.launch { controller.disconnect() }
    }

    private fun connectedDuration(sinceMillis: Long): Flow<Duration> = flow {
        while (true) {
            emit((SystemClock.elapsedRealtime() - sinceMillis).milliseconds)
            delay(1.seconds)
        }
    }
}
