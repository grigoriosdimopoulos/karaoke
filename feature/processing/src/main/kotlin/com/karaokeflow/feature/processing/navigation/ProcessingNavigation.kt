package com.karaokeflow.feature.processing.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.karaokeflow.feature.processing.ui.ProcessingScreen

object ProcessingNavigation {
    const val ROUTE = "processing"
    const val ROUTE_WITH_SONG = "processing/{songId}"
    const val ARG_SONG_ID = "songId"
}

fun NavGraphBuilder.processingGraph(navController: NavController) {
    composable(route = ProcessingNavigation.ROUTE_WITH_SONG) { backStackEntry ->
        val songId = backStackEntry.arguments?.getString(ProcessingNavigation.ARG_SONG_ID) ?: return@composable
        ProcessingScreen(
            songId = songId,
            onProcessingComplete = { navController.navigate("player/$songId") },
            onNavigateUp = { navController.navigateUp() },
        )
    }
}
