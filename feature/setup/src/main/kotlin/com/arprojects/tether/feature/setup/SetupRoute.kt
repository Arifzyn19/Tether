package com.arprojects.tether.feature.setup

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arprojects.tether.core.adb.isUsbDebuggingEnabled
import com.arprojects.tether.core.adb.openDeveloperOptions
import com.arprojects.tether.core.connection.PairingState

@Composable
fun SetupRoute(
    onExit: () -> Unit,
    onDone: () -> Unit,
    viewModel: SetupViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val currentOnDone by rememberUpdatedState(onDone)
    val isDone = state == SetupUiState.Done
    LaunchedEffect(isDone) {
        if (isDone) currentOnDone()
    }

    var isUsbDebuggingOn by remember { mutableStateOf(context.isUsbDebuggingEnabled()) }
    LifecycleResumeEffect(context) {
        isUsbDebuggingOn = context.isUsbDebuggingEnabled()
        onPauseOrDispose {}
    }

    var waitingForPermission by remember { mutableStateOf<SetupEvent?>(null) }
    // Ditolak pun tetap diteruskan: controller yang memutuskan dan menampilkan alasannya.
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        waitingForPermission?.let(viewModel::onEvent)
        waitingForPermission = null
    }

    val backEvent = state.backEvent
    BackHandler(enabled = backEvent != null) { backEvent?.let(viewModel::onEvent) }
    SetupScreen(
        state = state,
        isUsbDebuggingOn = isUsbDebuggingOn,
        onEvent = { event ->
            val missing = if (event.needsAdbPermissions) context.missingAdbPermissions() else emptyList()
            if (missing.isEmpty()) {
                viewModel.onEvent(event)
            } else {
                waitingForPermission = event
                permissions.launch(missing.toTypedArray())
            }
        },
        onBack = { if (backEvent == null) onExit() else viewModel.onEvent(backEvent) },
        onOpenDeveloperOptions = context::openDeveloperOptions,
        onOpenNotificationSettings = context::openNotificationSettings,
    )
}

/** `null` berarti keluar dari setup. */
private val SetupUiState.backEvent: SetupEvent?
    get() = when (this) {
        is SetupUiState.Install ->
            if (test is TestState.ConfirmHostKey) SetupEvent.RejectHostKey else SetupEvent.BackToForm

        is SetupUiState.Adb -> if (pairing is PairingState.WaitingForCode) SetupEvent.CancelPairing else null

        else -> null
    }

private val SetupEvent.needsAdbPermissions: Boolean
    get() = this == SetupEvent.StartPairing || this is SetupEvent.ActivateAdb

private fun Context.missingAdbPermissions(): List<String> = buildList {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) add(Manifest.permission.ACCESS_LOCAL_NETWORK)
}.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }

private fun Context.openNotificationSettings() = startActivity(
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
)
