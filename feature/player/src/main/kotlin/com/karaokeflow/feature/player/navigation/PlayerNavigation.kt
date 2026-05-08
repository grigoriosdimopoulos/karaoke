package com.karaokeflow.feature.player.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.karaokeflow.feature.player.ui.PlayerScreen

object PlayerNavigation {
    const val ROUTE = "player/{songId}"
    const val ARG_SONG_ID = "songId"

    fun route(songId: String) = "player/$songId"
}

fun NavGraphBuilder.playerGraph(navController: NavController) {
    composable(
        route = PlayerNavigation.ROUTE,
        arguments = listOf(navArgument(PlayerNavigation.ARG_SONG_ID) { type = NavType.StringType }),
    ) { backStackEntry ->
        val songId = backStackEntry.arguments?.getString(PlayerNavigation.ARG_SONG_ID) ?: return@composable
        PlayerScreen(
            songId = songId,
            onNavigateUp = { navController.navigateUp() },
        )
    }
}
