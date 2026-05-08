package com.karaokeflow.app

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import com.karaokeflow.feature.library.navigation.LibraryNavigation
import com.karaokeflow.feature.library.navigation.libraryGraph
import com.karaokeflow.feature.player.navigation.playerGraph
import com.karaokeflow.feature.processing.navigation.processingGraph
import com.karaokeflow.feature.settings.navigation.settingsGraph

@Composable
fun KaraokeNavHost(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = LibraryNavigation.ROUTE,
    ) {
        libraryGraph(navController)
        processingGraph(navController)
        playerGraph(navController)
        settingsGraph(navController)
    }
}
