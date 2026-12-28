package com.arprojects.tether.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arprojects.tether.core.adb.AdbClient
import com.arprojects.tether.core.connection.ConnectionController
import com.arprojects.tether.core.data.AutoStartStore
import com.arprojects.tether.core.data.ConnectionLog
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
    val isAutoStartOn: Boolean = false,
    /** Tether boleh menyalakan ulang Debugging nirkabel sendiri. */
    val canRestoreAdb: Boolean = false,
    val dialog: SettingsDialog? = null,
    val exit: SettingsExit? = null,
)

data class VpsSummary(val address: String, val remotePort: Int, val removeScript: String)

sealed interface SettingsDialog {
    data class RemotePort(val isInvalid: Boolean = false) : SettingsDialog
    data object Reset : SettingsDialog
    data class AdbRestore(val isWorking: Boolean = false, val error: AdbError? = null) : SettingsDialog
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
    data class SetAutoStart(val enabled: Boolean) : SettingsEvent
    data object ConfirmAdbRestore : SettingsEvent
    data object OpenBattery : SettingsEvent
    data object OpenLog : SettingsEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val vpsStore: VpsStore,
    private val keyStore: SshKeyStore,
    private val controller: ConnectionController,
    private val adb: AdbClient,
    private val autoStart: AutoStartStore,
    private val log: ConnectionLog,
) : ViewModel() {

    private val dialog = MutableStateFlow<SettingsDialog?>(null)
    private val exit = MutableStateFlow<SettingsExit?>(null)

    private val adbStatus = MutableStateFlow(AdbStatus())
    private var adbTcpJob: Job? = null
    private var grantJob: Job? = null

    val state: StateFlow<SettingsUiState> = combine(
        vpsStore.profile,
        adbStatus,
        autoStart.isEnabled,
        dialog,
        exit,
    ) { profile, adbStatus, isAutoStartOn, dialog, exit ->
        SettingsUiState(
            vps = profile?.config?.toSummary(),
            isAdbTcpOn = adbStatus.isTcpOn,
            isAutoStartOn = isAutoStartOn,
            canRestoreAdb = adbStatus.canRestore,
            dialog = dialog,
            exit = exit,
        )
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

    /** Mode TCP dan izinnya bisa berubah di luar aplikasi, misalnya setelah HP restart. */
    fun refreshAdb() {
        viewModelScope.launch { readAdbStatus() }
    }

    private suspend fun readAdbStatus() {
        adbStatus.value = AdbStatus(adb.isTcpReady(), adb.canRestoreWirelessDebugging)
    }

    fun setAutoStart(enabled: Boolean) {
        viewModelScope.launch {
            autoStart.setEnabled(enabled)
            // Tanpa izin ini mulai otomatis selalu berhenti di ADB, jadi tawarannya paling berguna di sini.
            if (enabled && !adb.canRestoreWirelessDebugging) dialog.value = SettingsDialog.AdbRestore()
        }
    }

    fun grantAdbRestore() {
        if (grantJob?.isActive == true) return
        dialog.value = SettingsDialog.AdbRestore(isWorking = true)
        grantJob = viewModelScope.launch {
            val error = adb.grantRestoreWirelessDebugging()
            readAdbStatus()
            // Dialog bisa sudah ditutup user sementara menunggu.
            dialog.update { current ->
                if (current is SettingsDialog.AdbRestore) error?.let { SettingsDialog.AdbRestore(error = it) } else current
            }
        }
    }

    fun turnOffAdbTcp() {
        if (adbTcpJob?.isActive == true) return
        dialog.value = SettingsDialog.AdbTcp(isWorking = true)
        adbTcpJob = viewModelScope.launch {
            // Tunnel yang masih hidup akan mengaktifkan mode TCP lagi saat menyambung ulang.
            controller.disconnect()
            val error = adb.disableTcp()
            readAdbStatus()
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
            autoStart.setEnabled(false)
            log.clear()
            exit.value = SettingsExit.ToHome
        }
    }

    private data class AdbStatus(val isTcpOn: Boolean? = null, val canRestore: Boolean = false)

    private fun VpsConfig.toSummary() = VpsSummary(address, remotePort, vpsRemoveScript(this))
}
