package com.arprojects.tether.core.data

import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class FileConnectionLogTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "log") }

    @Test
    fun `riwayat tetap ada setelah proses mati`() = runTest {
        log().run {
            add("Tersambung")
            add("Terputus")
        }
        runCurrent()
        assertEquals(listOf("Tersambung", "Terputus"), messages(log()))
    }

    @Test
    fun `hanya menyimpan yang terbaru`() = runTest {
        val log = log(capacity = 3)
        repeat(5) { log.add("$it") }
        assertEquals(listOf("2", "3", "4"), messages(log))
        assertEquals(3, file.readLines().size)
    }

    @Test
    fun `baris rusak dilewati`() = runTest {
        file.writeText("1000 Tersambung\nrusak\n\n2000 Terputus\n30")
        assertEquals(listOf("Tersambung", "Terputus", ""), messages(log()))
    }

    @Test
    fun `clear mengosongkan file`() = runTest {
        val log = log()
        log.add("Tersambung")
        log.clear()
        assertEquals(emptyList<String>(), messages(log))
        assertEquals("", file.readText())
    }

    private fun TestScope.log(capacity: Int = 500) =
        FileConnectionLog(file, now = { 1_000L }, capacity = capacity, scope = backgroundScope)

    private suspend fun TestScope.messages(log: ConnectionLog): List<String> {
        runCurrent()
        return log.entries.first().map { it.message }
    }
}
