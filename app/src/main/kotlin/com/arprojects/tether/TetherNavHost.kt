package com.arprojects.tether

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.arprojects.tether.core.designsystem.theme.TetherMotion
import com.arprojects.tether.core.designsystem.theme.TetherTheme
import com.arprojects.tether.feature.home.HomeRoute
import com.arprojects.tether.feature.settings.BatteryRoute
import com.arprojects.tether.feature.settings.LogRoute
import com.arprojects.tether.feature.settings.SettingsExit
import com.arprojects.tether.feature.settings.SettingsRoute
import com.arprojects.tether.feature.setup.SetupRoute
import kotlinx.serialization.Serializable

// Rute tidak boleh private: Navigation mencari serializer-nya lewat refleksi.

@Serializable
internal data object Home

/** Nama argumennya dibaca SetupViewModel lewat `EDIT_VPS_ARGUMENT` dan `ADB_ONLY_ARGUMENT`. */
@Serializable
internal data class Setup(val editVps: Boolean = false, val adbOnly: Boolean = false)

@Serializable
internal data object Settings

@Serializable
internal data object Battery

@Serializable
internal data object Log

@Composable
fun TetherNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(
        navController = navController,
        startDestination = Home,
        enterTransition = { fadeIn(TetherMotion.standard()) },
        exitTransition = { fadeOut(TetherMotion.standard()) },
        modifier = Modifier.background(TetherTheme.colors.background),
    ) {
        composable<Home> {
            HomeRoute(
                appName = stringResource(R.string.app_name),
                onOpenSettings = { navController.openOnce(Settings) },
                onOpenSetup = { navController.openOnce(Setup()) },
                onOpenAdbSetup = { navController.openOnce(Setup(adbOnly = true)) },
            )
        }
        composable<Setup> {
            SetupRoute(
                onExit = { navController.popBackStack() },
                onDone = { navController.popBackStack<Home>(inclusive = false) },
            )
        }
        composable<Settings> {
            SettingsRoute(
                onBack = { navController.popBackStack<Home>(inclusive = false) },
                onEditVps = { navController.openOnce(Setup(editVps = true)) },
                onSetupAdb = { navController.openOnce(Setup(adbOnly = true)) },
                onOpenBattery = { navController.openOnce(Battery) },
                onOpenLog = { navController.openOnce(Log) },
                onExit = { exit ->
                    navController.popBackStack<Home>(inclusive = false)
                    if (exit == SettingsExit.ToSetup) navController.openOnce(Setup())
                },
            )
        }
        composable<Battery> { BatteryRoute(onBack = { navController.popBackStack() }) }
        composable<Log> { LogRoute(onBack = { navController.popBackStack() }) }
    }
}

private fun NavHostController.openOnce(route: Any) = navigate(route) { launchSingleTop = true }
