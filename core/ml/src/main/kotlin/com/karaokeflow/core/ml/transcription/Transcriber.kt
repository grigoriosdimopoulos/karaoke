package com.karaokeflow.core.ml.transcription

import com.karaokeflow.core.domain.model.TranscriptionResult
import kotlinx.coroutines.flow.Flow
import java.io.File

/**
 * On-device speech-to-text transcriber backed by a Whisper-style TFLite model.
 *
 * Mode: batch processing. The full transcription result is emitted once inference completes.
 * [TranscriptionProgress.InProgress] emissions carry only percentage completion — no partial word segments.
 *
 * Threading contract: [transcribe] must run on @Named("MlInference") dispatcher.
 * Input requirement: mono WAV at 16kHz, 16-bit PCM (Whisper canonical format).
 */
interface Transcriber : AutoCloseable {

    /** BCP-47 language tag for default language. Null triggers automatic detection. */
    val defaultLanguage: String?

    /** Mel-spectrogram window size in milliseconds. */
    val windowSizeMs: Long

    /**
     * Transcribe [vocalFile] into word-level timed segments.
     *
     * @param vocalFile Mono WAV at 16kHz, 16-bit PCM
     * @param language BCP-47 language tag, or null for auto-detection
     * @param jobId WorkManager correlation ID
     * @return Flow emitting [TranscriptionProgress] updates
     */
    fun transcribe(
        vocalFile: File,
        language: String? = null,
        jobId: String,
    ): Flow<TranscriptionProgress>

    sealed class TranscriptionProgress {
        data class InProgress(
            val percentComplete: Float,
            val windowIndex: Int,
        ) : TranscriptionProgress()
        data class Completed(val result: TranscriptionResult) : TranscriptionProgress()
        data class Failed(val cause: TranscriptionException) : TranscriptionProgress()
    }
}

class TranscriptionException(
    message: String,
    cause: Throwable? = null,
    val isRecoverable: Boolean = false,
) : Exception(message, cause)
