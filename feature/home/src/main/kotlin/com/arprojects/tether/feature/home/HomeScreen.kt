package com.arprojects.tether.feature.home

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.arprojects.tether.core.designsystem.component.CommandField
import com.arprojects.tether.core.designsystem.component.StatusLabel
import com.arprojects.tether.core.designsystem.component.StatusTone
import com.arprojects.tether.core.designsystem.component.TetherButton
import com.arprojects.tether.core.designsystem.component.TetherButtonStyle
import com.arprojects.tether.core.designsystem.component.TetherIconButton
import com.arprojects.tether.core.designsystem.component.TetherTopBar
import com.arprojects.tether.core.designsystem.component.ThemePreviews
import com.arprojects.tether.core.designsystem.theme.TetherMotion
import com.arprojects.tether.core.designsystem.theme.TetherSpacing
import com.arprojects.tether.core.designsystem.theme.TetherTheme
import com.arprojects.tether.core.model.ConnectionProblem
import com.arprojects.tether.core.model.ConnectionState
import kotlin.time.Duration.Companion.minutes
import com.arprojects.tether.core.designsystem.R as DesignR

@Composable
fun HomeScreen(
    appName: String,
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(TetherTheme.colors.background)
            .safeDrawingPadding(),
    ) {
        TetherTopBar(title = appName) {
            TetherIconButton(
                icon = DesignR.drawable.ic_settings,
                contentDescription = stringResource(R.string.home_settings),
                onClick = { onEvent(HomeEvent.OpenSettings) },
            )
        }
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            // Bisa digulir agar isi tetap terbaca pada font besar atau layar pendek.
            StatusSection(
                state = state,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = TetherSpacing.screen, vertical = TetherSpacing.xl),
            )
        }
        PrimaryAction(
            connection = state.connection,
            onEvent = onEvent,
            modifier = Modifier.padding(TetherSpacing.screen),
        )
    }
}

@Composable
private fun StatusSection(state: HomeUiState, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(TetherSpacing.md), modifier = modifier) {
        Crossfade(
            targetState = state.connection,
            animationSpec = TetherMotion.standard(),
            label = "status",
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        ) { connection ->
            StatusLabel(text = stringResource(connection.statusText), tone = connection.tone)
        }

        if (state.vpsAddress != null) {
            Text(
                text = state.vpsAddress,
                style = TetherTheme.typography.mono,
                color = TetherTheme.colors.textSecondary,
            )
        }

        when (val connection = state.connection) {
            ConnectionState.NotConfigured -> Text(
                text = stringResource(R.string.home_not_configured_hint),
                color = TetherTheme.colors.textSecondary,
            )

            ConnectionState.Connected -> ConnectedDetails(state)

            is ConnectionState.ActionRequired -> Text(
                text = stringResource(connection.problem.message),
                color = TetherTheme.colors.error,
            )

            ConnectionState.Disconnected,
            ConnectionState.PreparingAdb,
            ConnectionState.ConnectingVps,
            ConnectionState.Reconnecting,
            -> Unit
        }
    }
}

@Composable
private fun ConnectedDetails(state: HomeUiState) {
    Text(
        text = state.connectedFor.toClockText(),
        style = TetherTheme.typography.mono,
        color = TetherTheme.colors.textSecondary,
    )
    if (state.adbCommand != null) {
        Column(
            verticalArrangement = Arrangement.spacedBy(TetherSpacing.sm),
            modifier = Modifier.padding(top = TetherSpacing.xl),
        ) {
            Text(
                text = stringResource(R.string.home_run_on_vps),
                style = TetherTheme.typography.caption,
                color = TetherTheme.colors.textSecondary,
            )
            CommandField(command = state.adbCommand)
        }
    }
}

@Composable
private fun PrimaryAction(
    connection: ConnectionState,
    onEvent: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val (label, event) = when (connection) {
        ConnectionState.NotConfigured -> R.string.home_action_setup to HomeEvent.StartSetup

        ConnectionState.Disconnected -> R.string.home_action_connect to HomeEvent.Connect

        ConnectionState.PreparingAdb,
        ConnectionState.ConnectingVps,
        -> R.string.home_action_cancel to HomeEvent.Disconnect

        ConnectionState.Connected,
        ConnectionState.Reconnecting,
        -> R.string.home_action_disconnect to HomeEvent.Disconnect

        is ConnectionState.ActionRequired -> connection.problem.action to HomeEvent.Resolve(connection.problem)
    }
    TetherButton(
        text = stringResource(label),
        onClick = { onEvent(event) },
        style = if (event == HomeEvent.Disconnect) TetherButtonStyle.Secondary else TetherButtonStyle.Primary,
        modifier = modifier,
    )
}

@get:StringRes
private val ConnectionState.statusText: Int
    get() = when (this) {
        ConnectionState.NotConfigured -> R.string.home_status_not_configured
        ConnectionState.Disconnected -> R.string.home_status_disconnected
        ConnectionState.PreparingAdb -> R.string.home_status_preparing_adb
        ConnectionState.ConnectingVps -> R.string.home_status_connecting_vps
        ConnectionState.Connected -> R.string.home_status_connected
        ConnectionState.Reconnecting -> R.string.home_status_reconnecting
        is ConnectionState.ActionRequired -> R.string.home_status_action_required
    }

private val ConnectionState.tone: StatusTone
    get() = when (this) {
        ConnectionState.Connected -> StatusTone.Connected
        is ConnectionState.ActionRequired -> StatusTone.Error
        else -> StatusTone.Neutral
    }

@get:StringRes
private val ConnectionProblem.message: Int
    get() = when (this) {
        ConnectionProblem.KeyRejected -> R.string.home_problem_key_rejected
        ConnectionProblem.HostKeyChanged -> R.string.home_problem_host_key_changed
    }

@get:StringRes
private val ConnectionProblem.action: Int
    get() = when (this) {
        ConnectionProblem.KeyRejected -> R.string.home_action_reinstall_key
        ConnectionProblem.HostKeyChanged -> R.string.home_action_check_fingerprint
    }

private class HomePreviewStates : PreviewParameterProvider<HomeUiState> {
    override val values = sequenceOf(
        ConnectionState.NotConfigured,
        ConnectionState.Disconnected,
        ConnectionState.ConnectingVps,
        ConnectionState.Connected,
        ConnectionState.ActionRequired(ConnectionProblem.HostKeyChanged),
    ).map { connection ->
        if (connection == ConnectionState.NotConfigured) {
            HomeUiState()
        } else {
            HomeUiState(
                connection = connection,
                vpsAddress = "root@203.0.113.7",
                connectedFor = 134.minutes,
                adbCommand = "adb connect 127.0.0.1:15555",
            )
        }
    }
}

@ThemePreviews
@Composable
private fun HomeScreenPreview(@PreviewParameter(HomePreviewStates::class) state: HomeUiState) {
    TetherTheme {
        HomeScreen(appName = "Tether", state = state, onEvent = {})
    }
}

@Preview(name = "Layar kecil, font besar", widthDp = 320, heightDp = 568, fontScale = 2f, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun HomeScreenLargeFontPreview() {
    TetherTheme {
        HomeScreen(
            appName = "Tether",
            state = HomePreviewStates().values.first { it.connection == ConnectionState.Connected },
            onEvent = {},
        )
    }
}
