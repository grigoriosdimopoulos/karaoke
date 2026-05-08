package com.karaokeflow.feature.settings.presentation

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<SettingsUiEvent>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<SettingsUiEvent> = _events.asSharedFlow()
}

data class SettingsUiState(
    val useGpuDelegate: Boolean = true,
    val modelQuality: ModelQuality = ModelQuality.BALANCED,
    val clearCacheOnDelete: Boolean = true,
)

enum class ModelQuality { FAST, BALANCED, ACCURATE }

sealed interface SettingsUiEvent {
    data class ShowSnackbar(val message: String) : SettingsUiEvent
}
