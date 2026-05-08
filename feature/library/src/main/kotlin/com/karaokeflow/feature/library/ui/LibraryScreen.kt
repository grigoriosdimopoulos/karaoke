package com.karaokeflow.feature.library.ui

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import com.karaokeflow.feature.library.presentation.LibraryViewModel

@Composable
fun LibraryScreen(
    onSongClick: (songId: String) -> Unit,
    onImportClick: () -> Unit,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    // Phase 4 implementation: song list, import FAB, empty state
}
