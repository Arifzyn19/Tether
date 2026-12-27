package com.arprojects.tether

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.arprojects.tether.feature.home.HomeScreen
import com.arprojects.tether.feature.home.HomeUiState
import kotlinx.serialization.Serializable

@Serializable
private data object HomeRoute

@Composable
fun TetherNavHost() {
    NavHost(navController = rememberNavController(), startDestination = HomeRoute) {
        composable<HomeRoute> {
            // Statis sampai :core:connection menyediakan state yang sebenarnya.
            HomeScreen(
                appName = stringResource(R.string.app_name),
                state = HomeUiState(),
                onEvent = {},
            )
        }
    }
}
