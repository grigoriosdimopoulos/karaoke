package com.karaokeflow.feature.library.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.karaokeflow.feature.library.ui.LibraryScreen

object LibraryNavigation {
    const val ROUTE = "library"
}

fun NavGraphBuilder.libraryGraph(navController: NavController) {
    composable(route = LibraryNavigation.ROUTE) {
        LibraryScreen(
            onSongClick = { songId ->
                navController.navigate("player/$songId")
            },
            onImportClick = {
                navController.navigate("processing")
            },
        )
    }
}
