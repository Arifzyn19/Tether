package com.arprojects.tether.core.model

sealed interface AdbError {
    /** Debugging nirkabel mati, tidak ada WiFi, atau discovery tidak menemukannya. */
    data object ServiceNotFound : AdbError
    data object LocalNetworkDenied : AdbError
    data object Unreachable : AdbError
    data object PairingRequired : AdbError

    /** Kode salah atau dialognya sudah tertutup; protokolnya tidak membedakan keduanya. */
    data object PairingRejected : AdbError
    data object TcpNotStarted : AdbError
    data object TcpStillOn : AdbError

    /** HP menolak perintah pemberian izin. Beberapa merek menguncinya di opsi pengembang. */
    data object PermissionNotGranted : AdbError
}
