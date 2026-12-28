package com.arprojects.tether.core.model

sealed interface TunnelError {
    data object NoNetwork : TunnelError
    data object HostNotFound : TunnelError
    data object HostUnreachable : TunnelError
    data object ConnectionLost : TunnelError

    /**
     * VPS menolak bind, biasanya karena sesi lama yang mati mendadak masih memegang port. SSH tidak menyebutkan
     * alasannya, jadi larangan port forwarding di VPS juga terbaca seperti ini.
     */
    data class RemotePortBusy(val port: Int) : TunnelError
    data object KeyRejected : TunnelError
    data class HostKeyUnknown(val offered: HostKey) : TunnelError
    data class HostKeyChanged(val approved: HostKey, val offered: HostKey) : TunnelError
}
