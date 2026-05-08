package com.karaokeflow.core.ml.separation

import com.karaokeflow.core.domain.model.StemSeparationResult
import kotlinx.coroutines.flow.Flow
import java.io.File

/**
 * On-device stem separator backed by a TFLite Demucs/Spleeter-style model.
 *
 * Threading contract: [separate] must be called from the @Named("MlInference")
 * dispatcher context. Never call from Main or IO dispatchers.
 *
 * Resource contract: call [close] when no longer needed. Safe to call multiple times.
 * The TFLite Interpreter is not thread-safe — the single-thread ML dispatcher enforces this.
 */
interface StemSeparator : AutoCloseable {

    /** Maximum audio duration per inference chunk. Input is chunked automatically beyond this. */
    val maxChunkDurationMs: Long

    /** Canonical sample rate required for input audio. */
    val requiredSampleRate: Int

    /**
     * Separate [inputFile] into 2-stem outputs (vocal + instrumental).
     *
     * @param inputFile PCM-encoded WAV at [requiredSampleRate], 16-bit stereo
     * @param jobId WorkManager correlation ID used for progress persistence
     * @return Flow emitting [SeparationProgress] updates, terminating with [SeparationProgress.Completed]
     *         or [SeparationProgress.Failed]
     */
    fun separate(inputFile: File, jobId: String): Flow<SeparationProgress>

    sealed class SeparationProgress {
        data class InProgress(val percentComplete: Float, val chunkIndex: Int) : SeparationProgress()
        data class Completed(val result: StemSeparationResult) : SeparationProgress()
        data class Failed(val cause: StemSeparationException) : SeparationProgress()
    }
}

class StemSeparationException(
    message: String,
    cause: Throwable? = null,
    val isRecoverable: Boolean = false,
) : Exception(message, cause)
