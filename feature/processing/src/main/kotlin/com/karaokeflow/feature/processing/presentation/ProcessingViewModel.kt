package com.karaokeflow.feature.processing.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.karaokeflow.core.domain.model.ProcessingJob
import com.karaokeflow.core.domain.usecase.GetProcessingStatusUseCase
import com.karaokeflow.core.domain.usecase.StartProcessingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProcessingViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val startProcessingUseCase: StartProcessingUseCase,
    private val getProcessingStatusUseCase: GetProcessingStatusUseCase,
) : ViewModel() {

    private val songId: String = checkNotNull(savedStateHandle["songId"])

    val uiState: StateFlow<ProcessingUiState> = getProcessingStatusUseCase(songId)
        .map { job ->
            when {
                job == null -> ProcessingUiState.Starting
                else -> ProcessingUiState.InProgress(job)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ProcessingUiState.Starting,
        )

    private val _events = MutableSharedFlow<ProcessingUiEvent>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<ProcessingUiEvent> = _events.asSharedFlow()

    fun startProcessing() {
        viewModelScope.launch {
            startProcessingUseCase(songId).onFailure { error ->
                _events.emit(ProcessingUiEvent.ShowError(error.message ?: "Processing failed to start"))
            }
        }
    }
}

sealed interface ProcessingUiState {
    object Starting : ProcessingUiState
    data class InProgress(val job: ProcessingJob) : ProcessingUiState
    data class Error(val message: String) : ProcessingUiState
}

sealed interface ProcessingUiEvent {
    data class ShowError(val message: String) : ProcessingUiEvent
    data class NavigateToPlayer(val songId: String) : ProcessingUiEvent
}
