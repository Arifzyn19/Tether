package com.arprojects.tether.feature.setup

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arprojects.tether.core.adb.AdbClient
import com.arprojects.tether.core.connection.AdbSetupController
import com.arprojects.tether.core.connection.ConnectionController
import com.arprojects.tether.core.connection.PairingState
import com.arprojects.tether.core.data.SshKeyStore
import com.arprojects.tether.core.data.VpsStore
import com.arprojects.tether.core.model.DEFAULT_REMOTE_PORT
import com.arprojects.tether.core.model.HostKey
import com.arprojects.tether.core.model.TunnelError
import com.arprojects.tether.core.model.VpsConfig
import com.arprojects.tether.core.model.VpsFormResult
import com.arprojects.tether.core.model.validateVpsForm
import com.arprojects.tether.core.tunnel.TunnelClient
import com.arprojects.tether.core.tunnel.vpsInstallScript
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Nama argumen navigasi: mulai dari formulir walau VPS sudah tersimpan. */
const val EDIT_VPS_ARGUMENT = "editVps"

/** Nama argumen navigasi: VPS sudah beres, langsung ke langkah ADB. */
const val ADB_ONLY_ARGUMENT = "adbOnly"

@HiltViewModel
class SetupViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val vpsStore: VpsStore,
    private val keyStore: SshKeyStore,
    private val tunnelClient: TunnelClient,
    private val controller: ConnectionController,
    private val adb: AdbClient,
    private val adbSetup: AdbSetupController,
) : ViewModel() {

    private val _state = MutableStateFlow<SetupUiState>(SetupUiState.Loading)
    val state: StateFlow<SetupUiState> = _state.asStateFlow()

    private var testJob: Job? = null

    init {
        viewModelScope.launch {
            val config = vpsStore.profile.first()?.config
            when {
                config == null || savedStateHandle.get<Boolean>(EDIT_VPS_ARGUMENT) == true ->
                    _state.value = SetupUiState.Form(config)

                savedStateHandle.get<Boolean>(ADB_ONLY_ARGUMENT) == true -> showAdb()

                else -> showInstall(config)
            }
        }
        viewModelScope.launch { adbSetup.state.collect(::onPairingChanged) }
    }

    fun onEvent(event: SetupEvent) {
        when (event) {
            is SetupEvent.SubmitForm -> submitForm(event)
            SetupEvent.Test -> startTest(approve = null)
            is SetupEvent.ApproveHostKey -> startTest(approve = event.hostKey)
            SetupEvent.RejectHostKey -> updateTest(TestState.Idle)
            SetupEvent.BackToForm -> backToForm()
            SetupEvent.StartPairing -> adbSetup.startPairing()
            SetupEvent.CancelPairing -> adbSetup.cancel()
            is SetupEvent.ActivateAdb -> adbSetup.activate(event.port.trim().toIntOrNull()?.takeIf { it in 1..65535 })
            SetupEvent.Connect -> {
                controller.connect()
                _state.value = SetupUiState.Done
            }
        }
    }

    private fun submitForm(form: SetupEvent.SubmitForm) {
        viewModelScope.launch {
            val saved = vpsStore.profile.first()?.config
            val remotePort = saved?.remotePort ?: DEFAULT_REMOTE_PORT
            when (val result = validateVpsForm(form.host, form.sshPort, form.username, remotePort)) {
                is VpsFormResult.Invalid -> _state.value = SetupUiState.Form(saved, result.fields)

                is VpsFormResult.Valid -> {
                    if (result.config != saved) {
                        controller.disconnect()
                        vpsStore.saveConfig(result.config)
                    }
                    showInstall(result.config)
                }
            }
        }
    }

    private suspend fun showInstall(config: VpsConfig) {
        _state.value = SetupUiState.Install(
            username = config.username,
            remotePort = config.remotePort,
            script = vpsInstallScript(config, keyStore.getOrCreate().openSshPublicKey),
        )
    }

    private fun startTest(approve: HostKey?) {
        if (testJob?.isActive == true) return
        updateTest(TestState.Running)
        testJob = viewModelScope.launch {
            if (approve != null) vpsStore.approveHostKey(approve)
            // Tunnel yang masih hidup memegang port yang sama dan membuat tes gagal.
            controller.disconnect()
            val profile = vpsStore.profile.first() ?: return@launch
            val error = tunnelClient.withTunnel(
                config = profile.config,
                keyPair = keyStore.getOrCreate(),
                approvedHostKey = profile.approvedHostKey,
                block = {},
            )
            when (error) {
                null -> {
                    vpsStore.markVerified()
                    showAdb()
                }

                is TunnelError.HostKeyUnknown -> updateTest(TestState.ConfirmHostKey(error.offered, previous = null))
                is TunnelError.HostKeyChanged -> updateTest(TestState.ConfirmHostKey(error.offered, error.approved))
                else -> updateTest(TestState.Failed(error))
            }
        }
    }

    private suspend fun showAdb() {
        when {
            adb.isTcpReady() -> showFinish()

            // Sisa dari setup sebelumnya, padahal mode TCP sudah mati lagi.
            adbSetup.state.value == PairingState.Ready -> {
                adbSetup.cancel()
                _state.value = SetupUiState.Adb(PairingState.Idle)
            }

            else -> _state.value = SetupUiState.Adb(adbSetup.state.value)
        }
    }

    private suspend fun onPairingChanged(pairing: PairingState) {
        if (_state.value !is SetupUiState.Adb) return
        // Status Ready tidak direset di sini, karena notifikasi hasilnya membaca status yang sama.
        if (pairing == PairingState.Ready) showFinish() else _state.value = SetupUiState.Adb(pairing)
    }

    private suspend fun showFinish() {
        val config = vpsStore.profile.first()?.config ?: return
        _state.value = SetupUiState.Finish(config.adbCommand)
    }

    private fun backToForm() {
        testJob?.cancel()
        viewModelScope.launch { _state.value = SetupUiState.Form(vpsStore.profile.first()?.config) }
    }

    private fun updateTest(test: TestState) = _state.update { state ->
        if (state is SetupUiState.Install) state.copy(test = test) else state
    }
}
