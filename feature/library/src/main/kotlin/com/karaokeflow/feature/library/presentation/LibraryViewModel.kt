package com.karaokeflow.feature.library.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.karaokeflow.core.domain.model.Song
import com.karaokeflow.core.domain.repository.SongRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val songRepository: SongRepository,
) : ViewModel() {

    val uiState: StateFlow<LibraryUiState> = songRepository.observeAll()
        .map { songs ->
            if (songs.isEmpty()) LibraryUiState.Empty
            else LibraryUiState.Songs(songs)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LibraryUiState.Loading,
        )

    private val _events = MutableSharedFlow<LibraryUiEvent>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<LibraryUiEvent> = _events.asSharedFlow()
}

sealed interface LibraryUiState {
    object Loading : LibraryUiState
    object Empty : LibraryUiState
    data class Songs(val songs: List<Song>) : LibraryUiState
    data class Error(val message: String) : LibraryUiState
}

sealed interface LibraryUiEvent {
    data class NavigateToPlayer(val songId: String) : LibraryUiEvent
    data class ShowSnackbar(val message: String) : LibraryUiEvent
}
