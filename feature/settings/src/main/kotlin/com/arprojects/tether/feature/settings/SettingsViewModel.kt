package com.arprojects.tether.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arprojects.tether.core.adb.AdbClient
import com.arprojects.tether.core.connection.ConnectionController
import com.arprojects.tether.core.data.SshKeyStore
import com.arprojects.tether.core.data.VpsStore
import com.arprojects.tether.core.model.AdbError
import com.arprojects.tether.core.model.VpsConfig
import com.arprojects.tether.core.model.parseRemotePort
import com.arprojects.tether.core.tunnel.vpsRemoveScript
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val vps: VpsSummary? = null,
    /** `null` selama belum diperiksa. */
    val isAdbTcpOn: Boolean? = null,
    val dialog: SettingsDialog? = null,
    val exit: SettingsExit? = null,
)

data class VpsSummary(val address: String, val remotePort: Int, val removeScript: String)

sealed interface SettingsDialog {
    data class RemotePort(val isInvalid: Boolean = false) : SettingsDialog
    data object Reset : SettingsDialog
    data class AdbTcp(val isWorking: Boolean = false, val error: AdbError? = null) : SettingsDialog
}

enum class SettingsExit { ToSetup, ToHome }

sealed interface SettingsEvent {
    data object OpenVps : SettingsEvent
    data class OpenDialog(val dialog: SettingsDialog) : SettingsEvent
    data object DismissDialog : SettingsEvent
    data class SaveRemotePort(val text: String) : SettingsEvent
    data object ConfirmReset : SettingsEvent
    data object OpenAdbSetup : SettingsEvent
    data object ConfirmAdbTcpOff : SettingsEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val vpsStore: VpsStore,
    private val keyStore: SshKeyStore,
    private val controller: ConnectionController,
    private val adb: AdbClient,
) : ViewModel() {

    private val dialog = MutableStateFlow<SettingsDialog?>(null)
    private val exit = MutableStateFlow<SettingsExit?>(null)

    private val isAdbTcpOn = MutableStateFlow<Boolean?>(null)
    private var adbTcpJob: Job? = null

    val state: StateFlow<SettingsUiState> = combine(
        vpsStore.profile,
        isAdbTcpOn,
        dialog,
        exit,
    ) { profile, isAdbTcpOn, dialog, exit ->
        SettingsUiState(profile?.config?.toSummary(), isAdbTcpOn, dialog, exit)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun openDialog(value: SettingsDialog) {
        dialog.value = value
    }

    fun dismissDialog() {
        dialog.value = null
    }

    fun saveRemotePort(text: String) {
        val port = parseRemotePort(text)
        if (port == null) {
            dialog.value = SettingsDialog.RemotePort(isInvalid = true)
            return
        }
        dialog.value = null
        viewModelScope.launch {
            val config = vpsStore.profile.first()?.config ?: return@launch
            if (config.remotePort == port) return@launch
            controller.disconnect()
            vpsStore.saveConfig(config.copy(remotePort = port))
            exit.value = SettingsExit.ToSetup
        }
    }

    /** Mode TCP bisa berubah di luar aplikasi, misalnya setelah HP restart. */
    fun refreshAdbTcp() {
        viewModelScope.launch { isAdbTcpOn.value = adb.isTcpReady() }
    }

    fun turnOffAdbTcp() {
        if (adbTcpJob?.isActive == true) return
        dialog.value = SettingsDialog.AdbTcp(isWorking = true)
        adbTcpJob = viewModelScope.launch {
            // Tunnel yang masih hidup akan mengaktifkan mode TCP lagi saat menyambung ulang.
            controller.disconnect()
            val error = adb.disableTcp()
            isAdbTcpOn.value = adb.isTcpReady()
            // Dialog bisa sudah ditutup user sementara menunggu.
            dialog.update { current ->
                if (current is SettingsDialog.AdbTcp) error?.let { SettingsDialog.AdbTcp(error = it) } else current
            }
        }
    }

    fun reset() {
        dialog.value = null
        viewModelScope.launch {
            controller.disconnect()
            keyStore.delete()
            vpsStore.clear()
            exit.value = SettingsExit.ToHome
        }
    }

    private fun VpsConfig.toSummary() = VpsSummary(address, remotePort, vpsRemoveScript(this))
}
