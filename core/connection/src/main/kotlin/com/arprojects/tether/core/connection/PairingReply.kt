package com.arprojects.tether.core.connection

/** Sengaja bukan data class agar [code] tidak ikut tercetak lewat `toString`. */
internal class PairingReply(val port: Int?, val code: String)

private val Reply = Regex("""(?:(?:\S*:)?(\d{1,5})\s+)?(\d{6})""")

/** Menerima `482910`, atau `37123 482910` jika port tidak ditemukan otomatis. */
internal fun parsePairingReply(text: String): PairingReply? {
    val (port, code) = Reply.matchEntire(text.trim())?.destructured ?: return null
    if (port.isEmpty()) return PairingReply(port = null, code)
    return port.toInt().takeIf { it in 1..65535 }?.let { PairingReply(it, code) }
}
