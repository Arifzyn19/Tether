package com.arprojects.tether.core.model

enum class VpsField { Host, SshPort, Username }

sealed interface VpsFormResult {
    data class Valid(val config: VpsConfig) : VpsFormResult
    data class Invalid(val fields: Set<VpsField>) : VpsFormResult
}

private val HostLabel = Regex("[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?")
private val Ipv6 = Regex("[0-9A-Fa-f:.]*:[0-9A-Fa-f:.]*:[0-9A-Fa-f:.]*")
private val NumericHost = Regex("[0-9.]+")

// Username ikut masuk ke skrip shell di VPS, jadi hanya bentuk yang aman yang diterima.
private val Username = Regex("[a-z_][a-z0-9_-]{0,31}")

// Port di bawah 1024 hanya bisa dibuka root di VPS.
private val RemotePorts = 1024..65535

fun validateVpsForm(host: String, sshPort: String, username: String, remotePort: Int): VpsFormResult {
    val cleanHost = host.trim()
    val cleanUsername = username.trim()
    val port = parsePort(sshPort, 1..65535)
    val invalid = buildSet {
        if (!isValidHost(cleanHost)) add(VpsField.Host)
        if (port == null) add(VpsField.SshPort)
        if (!Username.matches(cleanUsername)) add(VpsField.Username)
    }
    return if (invalid.isEmpty() && port != null) {
        VpsFormResult.Valid(VpsConfig(cleanHost, port, cleanUsername, remotePort))
    } else {
        VpsFormResult.Invalid(invalid)
    }
}

fun parseRemotePort(text: String): Int? = parsePort(text, RemotePorts)

private fun parsePort(text: String, range: IntRange): Int? {
    val digits = text.trim()
    return digits.takeIf { it.isNotEmpty() && it.all { char -> char in '0'..'9' } }
        ?.toIntOrNull()
        ?.takeIf { it in range }
}

private fun isValidHost(host: String): Boolean = when {
    host.length > 253 -> false
    Ipv6.matches(host) -> true
    NumericHost.matches(host) -> isIpv4(host)
    else -> host.split('.').all(HostLabel::matches)
}

private fun isIpv4(host: String): Boolean {
    val parts = host.split('.')
    return parts.size == 4 && parts.all { it.length in 1..3 && it.toInt() <= 255 }
}
