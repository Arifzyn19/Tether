package com.arprojects.tether.feature.settings

import com.arprojects.tether.core.model.LogEntry
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class LogUiStateTest {

    @Test
    fun `tampil dari yang terbaru dan disalin dari yang terlama`() {
        val state = listOf(LogEntry(0, "Tersambung"), LogEntry(61_000, "Terputus"))
            .toUiState(ZoneId.of("Asia/Jakarta"))
        assertEquals("Terputus", state.lines?.first()?.message)
        assertEquals("01/01 07:00:00  Tersambung\n01/01 07:01:01  Terputus", state.text)
    }
}
