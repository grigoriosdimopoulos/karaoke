package com.karaokeflow.feature.settings.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.karaokeflow.feature.settings.ui.SettingsScreen

object SettingsNavigation {
    const val ROUTE = "settings"
}

fun NavGraphBuilder.settingsGraph(navController: NavController) {
    composable(route = SettingsNavigation.ROUTE) {
        SettingsScreen(onNavigateUp = { navController.navigateUp() })
    }
}
