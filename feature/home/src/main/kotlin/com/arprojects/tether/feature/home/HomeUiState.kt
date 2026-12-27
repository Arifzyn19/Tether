package com.arprojects.tether.feature.home

import com.arprojects.tether.core.model.ConnectionProblem
import com.arprojects.tether.core.model.ConnectionState
import kotlin.time.Duration

data class HomeUiState(
    /** `null` selama config belum selesai dibaca. */
    val connection: ConnectionState? = null,
    val vpsAddress: String? = null,
    val connectedFor: Duration = Duration.ZERO,
    val adbCommand: String? = null,
)

sealed interface HomeEvent {
    data object OpenSettings : HomeEvent
    data object StartSetup : HomeEvent
    data object Connect : HomeEvent
    data object Disconnect : HomeEvent
    data class Resolve(val problem: ConnectionProblem) : HomeEvent
}
