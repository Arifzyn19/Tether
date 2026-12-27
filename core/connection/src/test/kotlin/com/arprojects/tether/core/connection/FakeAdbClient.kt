package com.arprojects.tether.core.connection

import com.arprojects.tether.core.adb.AdbClient
import com.arprojects.tether.core.model.AdbError
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeAdbClient : AdbClient {
    var isReady = true
    var enableError: AdbError? = null
    var enableGate: CompletableDeferred<Unit>? = null
    var enables = 0
    val pairings = mutableListOf<Pair<Int, String>>()
    val acceptedCode = "482910"

    override val pairingPort = MutableStateFlow<Int?>(null)

    override suspend fun isTcpReady() = isReady

    override suspend fun pair(port: Int, code: String): AdbError? {
        pairings += port to code
        return if (code == acceptedCode) null else AdbError.PairingRejected
    }

    override suspend fun enableTcp(connectPort: Int?): AdbError? {
        enables++
        enableGate?.await()
        if (enableError == null) isReady = true
        return enableError
    }

    override var canRestoreWirelessDebugging = false

    override suspend fun grantRestoreWirelessDebugging(): AdbError? {
        canRestoreWirelessDebugging = true
        return null
    }

    override suspend fun disableTcp(): AdbError? {
        isReady = false
        return null
    }
}
