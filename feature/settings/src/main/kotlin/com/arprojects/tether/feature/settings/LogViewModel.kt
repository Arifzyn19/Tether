package com.arprojects.tether.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arprojects.tether.core.data.ConnectionLog
import com.arprojects.tether.core.model.LogEntry
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** [lines] dari yang terbaru, atau `null` selama belum dibaca. */
data class LogUiState(val lines: List<LogLine>? = null) {
    /** Dari yang terlama, seperti log pada umumnya. */
    val text: String
        get() = lines.orEmpty().asReversed().joinToString("\n") { "${it.time}  ${it.message}" }
}

data class LogLine(val time: String, val message: String)

@HiltViewModel
class LogViewModel @Inject constructor(log: ConnectionLog) : ViewModel() {

    val state: StateFlow<LogUiState> = log.entries
        .map { it.toUiState(ZoneId.systemDefault()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LogUiState())
}

private val TimeFormat = DateTimeFormatter.ofPattern("dd/MM HH:mm:ss", Locale.ROOT)

internal fun List<LogEntry>.toUiState(zone: ZoneId) = LogUiState(
    asReversed().map { LogLine(TimeFormat.format(Instant.ofEpochMilli(it.atMillis).atZone(zone)), it.message) },
)
