package com.arprojects.tether.core.model

const val DEFAULT_SSH_PORT = 22
const val DEFAULT_REMOTE_PORT = 15555

data class VpsConfig(
    val host: String,
    val sshPort: Int,
    val username: String,
    val remotePort: Int = DEFAULT_REMOTE_PORT,
) {
    val address: String
        get() = "$username@$host" + if (sshPort == DEFAULT_SSH_PORT) "" else ":$sshPort"

    val adbCommand: String
        get() = "adb connect 127.0.0.1:$remotePort"
}

data class VpsProfile(
    val config: VpsConfig,
    val approvedHostKey: HostKey?,
    /** Tes koneksi pernah berhasil dengan config ini. */
    val isVerified: Boolean,
)
