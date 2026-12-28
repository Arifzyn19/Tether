package com.arprojects.tether.feature.home

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arprojects.tether.core.adb.openDeveloperOptions
import com.arprojects.tether.core.model.AdbError
import com.arprojects.tether.core.model.ConnectionProblem
import com.arprojects.tether.core.model.ConnectionState

@Composable
fun HomeRoute(
    appName: String,
    onOpenSettings: () -> Unit,
    onOpenSetup: () -> Unit,
    onOpenAdbSetup: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Ditolak pun tetap diteruskan: controller yang memutuskan dan menampilkan alasannya.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.connect()
    }

    ConnectionHaptics(state.connection)
    HomeScreen(
        appName = appName,
        state = state,
        onEvent = { event ->
            when (event) {
                HomeEvent.OpenSettings -> onOpenSettings()

                HomeEvent.StartSetup -> onOpenSetup()

                HomeEvent.Connect -> if (context.needsNotificationPermission()) {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    viewModel.connect()
                }

                HomeEvent.Disconnect -> viewModel.disconnect()

                is HomeEvent.Resolve -> when (event.problem) {
                    ConnectionProblem.NotificationsDisabled -> {
                        viewModel.disconnect()
                        context.openNotificationSettings()
                    }

                    ConnectionProblem.KeyRejected,
                    ConnectionProblem.KeyMissing,
                    ConnectionProblem.HostKeyNotApproved,
                    ConnectionProblem.HostKeyChanged,
                    ConnectionProblem.RemotePortRefused,
                    -> onOpenSetup()

                    ConnectionProblem.AdbNotReady(AdbError.ServiceNotFound) -> {
                        viewModel.disconnect()
                        context.openDeveloperOptions()
                    }

                    is ConnectionProblem.AdbNotReady -> onOpenAdbSetup()
                }
            }
        },
    )
}

@Composable
private fun ConnectionHaptics(connection: ConnectionState?) {
    val haptics = LocalHapticFeedback.current
    val isConnected = connection is ConnectionState.Connected
    var wasConnected by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(connection == null, isConnected) {
        if (connection == null) return@LaunchedEffect
        if (wasConnected != null && wasConnected != isConnected) {
            haptics.performHapticFeedback(if (isConnected) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
        }
        wasConnected = isConnected
    }
}

private fun Context.needsNotificationPermission(): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

private fun Context.openNotificationSettings() = startActivity(
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
)
