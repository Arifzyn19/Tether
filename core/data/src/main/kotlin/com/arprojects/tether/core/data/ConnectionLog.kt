package com.arprojects.tether.core.data

import com.arprojects.tether.core.model.LogEntry
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

/** Riwayat koneksi di HP ini. Pemanggil tidak boleh memasukkan private key atau kode pairing. */
interface ConnectionLog {
    /** Dari yang terlama. */
    val entries: Flow<List<LogEntry>>

    fun add(message: String)
    fun clear()
}

/** Disimpan ke file agar riwayat semalam tetap ada walau prosesnya sempat dimatikan sistem. */
internal class FileConnectionLog(
    private val file: File,
    private val now: () -> Long,
    private val capacity: Int = 500,
    scope: CoroutineScope,
) : ConnectionLog {

    private sealed interface Change {
        class Add(val entry: LogEntry) : Change
        data object Clear : Change
    }

    private val changes = Channel<Change>(Channel.UNLIMITED)
    private val current = MutableStateFlow<List<LogEntry>?>(null)
    override val entries: Flow<List<LogEntry>> = current.filterNotNull()

    init {
        scope.launch {
            var saved = read()
            current.value = saved
            for (change in changes) {
                saved = when (change) {
                    is Change.Add -> (saved + change.entry).takeLast(capacity)
                    Change.Clear -> emptyList()
                }
                current.value = saved
                write(saved)
            }
        }
    }

    override fun add(message: String) {
        changes.trySend(Change.Add(LogEntry(now(), message.replace('\n', ' '))))
    }

    override fun clear() {
        changes.trySend(Change.Clear)
    }

    private fun read(): List<LogEntry> = try {
        file.readLines().mapNotNull(::parse).takeLast(capacity)
    } catch (_: IOException) {
        emptyList()
    }

    private fun write(entries: List<LogEntry>) {
        try {
            file.writeText(entries.joinToString("") { "${it.atMillis} ${it.message}\n" })
        } catch (_: IOException) {
            // Penyimpanan penuh tidak boleh memutus koneksi; riwayatnya masih ada di memori.
        }
    }
}

/** Baris terakhir bisa terpotong jika proses mati saat menulis. */
private fun parse(line: String): LogEntry? {
    val atMillis = line.substringBefore(' ').toLongOrNull() ?: return null
    return LogEntry(atMillis, line.substringAfter(' ', missingDelimiterValue = ""))
}
