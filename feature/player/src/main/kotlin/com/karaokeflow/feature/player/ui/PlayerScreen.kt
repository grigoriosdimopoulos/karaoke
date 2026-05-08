package com.karaokeflow.feature.player.ui

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import com.karaokeflow.feature.player.presentation.PlayerViewModel

@Composable
fun PlayerScreen(
    songId: String,
    onNavigateUp: () -> Unit,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    // Phase 4 implementation: lyric scroll, player controls, stem mix sliders, pitch/tempo controls
}
