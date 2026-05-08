package com.karaokeflow.feature.player.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.karaokeflow.core.audio.engine.AudioEngine
import com.karaokeflow.core.audio.engine.PlaybackState
import com.karaokeflow.core.domain.model.Lyric
import com.karaokeflow.core.domain.model.Song
import com.karaokeflow.core.domain.model.StemMix
import com.karaokeflow.core.domain.usecase.GetSongWithLyricsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlayerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getSongWithLyricsUseCase: GetSongWithLyricsUseCase,
    private val audioEngine: AudioEngine,
) : ViewModel() {

    private val songId: String = checkNotNull(savedStateHandle["songId"])

    val uiState: StateFlow<PlayerUiState> = combine(
        getSongWithLyricsUseCase(songId),
        audioEngine.playbackState,
        audioEngine.positionMs,
        audioEngine.stemMix,
    ) { (song, lyrics), playbackState, positionMs, stemMix ->
        if (song == null) {
            PlayerUiState.Error("Song not found")
        } else {
            PlayerUiState.Ready(
                song = song,
                lyrics = lyrics,
                playbackState = playbackState,
                positionMs = positionMs,
                activeLyricIndex = lyrics.indexOfLast { it.startMs <= positionMs },
                stemMix = stemMix,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlayerUiState.Loading,
    )

    private val _events = MutableSharedFlow<PlayerUiEvent>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<PlayerUiEvent> = _events.asSharedFlow()

    fun onPlayPauseToggle() {
        viewModelScope.launch {
            when (audioEngine.playbackState.value) {
                is PlaybackState.Playing -> audioEngine.pause()
                is PlaybackState.Paused, is PlaybackState.Ready -> audioEngine.play()
                else -> Unit
            }
        }
    }

    fun onSeekTo(positionMs: Long) {
        viewModelScope.launch { audioEngine.seekTo(positionMs) }
    }

    fun onStemMixChange(vocalVolume: Float, instrumentalVolume: Float) {
        audioEngine.setStemMix(vocalVolume, instrumentalVolume)
    }

    fun onPitchShift(semitones: Int) {
        audioEngine.setPitchShift(semitones)
    }

    fun onTempoChange(factor: Float) {
        audioEngine.setTempoFactor(factor)
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }
}

sealed interface PlayerUiState {
    object Loading : PlayerUiState
    data class Ready(
        val song: Song,
        val lyrics: List<Lyric>,
        val playbackState: PlaybackState,
        val positionMs: Long,
        val activeLyricIndex: Int,
        val stemMix: StemMix,
    ) : PlayerUiState
    data class Error(val message: String) : PlayerUiState
}

sealed interface PlayerUiEvent {
    data class ShowSnackbar(val message: String) : PlayerUiEvent
}
