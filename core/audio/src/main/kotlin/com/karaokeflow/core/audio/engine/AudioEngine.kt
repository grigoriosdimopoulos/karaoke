package com.karaokeflow.core.audio.engine

import com.karaokeflow.core.domain.model.StemMix
import kotlinx.coroutines.flow.StateFlow
import java.io.File

/**
 * Controls karaoke audio playback with per-stem mixing.
 *
 * Lifecycle contract:
 * - Create on Main thread (ExoPlayer requires Looper).
 * - [release] must be called on Main thread in Activity/Fragment onDestroy.
 * - All suspend functions must be called from a coroutine with Main dispatcher context.
 *
 * [positionMs] is updated every [AppConstants.POSITION_POLL_INTERVAL_MS] ms via a HandlerThread
 * polling ExoPlayer.currentPosition. Do NOT use coroutine delay() for timing-critical lyric sync.
 */
interface AudioEngine {

    /** Current playback state. Starts as [PlaybackState.Idle]. */
    val playbackState: StateFlow<PlaybackState>

    /** Current playback position in milliseconds, polled at ~50ms resolution. */
    val positionMs: StateFlow<Long>

    /** Current stem volume mix. */
    val stemMix: StateFlow<StemMix>

    /**
     * Prepare the engine for playback with the given stem files.
     * Suspends until buffering is complete or throws [AudioEngineException].
     *
     * @param startPositionMs Seek target for resume-after-crash scenarios
     */
    suspend fun prepare(
        vocalFile: File,
        instrumentalFile: File,
        startPositionMs: Long = 0L,
    )

    suspend fun play()
    suspend fun pause()

    /**
     * Seek to [positionMs] and synchronously emit the new position to [positionMs] StateFlow.
     * Callers must not assume the previous lyric highlight is still valid after this call.
     */
    suspend fun seekTo(positionMs: Long)

    /** Adjust vocal/instrumental balance. Values must be in [0.0, 1.0]. */
    fun setStemMix(vocalVolume: Float, instrumentalVolume: Float)

    /**
     * Shift playback pitch without affecting tempo.
     * @param semitones Range: -12 to +12
     */
    fun setPitchShift(semitones: Int)

    /**
     * Adjust playback tempo without affecting pitch.
     * @param factor Range: 0.5 (half speed) to 2.0 (double speed)
     */
    fun setTempoFactor(factor: Float)

    /** Release all ExoPlayer, MediaSession, and HandlerThread resources. */
    fun release()
}

sealed class PlaybackState {
    object Idle : PlaybackState()
    object Preparing : PlaybackState()
    data class Ready(val durationMs: Long) : PlaybackState()
    object Playing : PlaybackState()
    object Paused : PlaybackState()
    data class Buffering(val percentReady: Int) : PlaybackState()
    data class Error(val cause: AudioEngineException) : PlaybackState()
    object Ended : PlaybackState()
}

class AudioEngineException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)
