package com.karaokeflow.feature.processing.ui

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import com.karaokeflow.feature.processing.presentation.ProcessingViewModel

@Composable
fun ProcessingScreen(
    songId: String,
    onProcessingComplete: () -> Unit,
    onNavigateUp: () -> Unit,
    viewModel: ProcessingViewModel = hiltViewModel(),
) {
    // Phase 3 implementation: per-stage progress cards, cancel button, thermal-pause state
}
