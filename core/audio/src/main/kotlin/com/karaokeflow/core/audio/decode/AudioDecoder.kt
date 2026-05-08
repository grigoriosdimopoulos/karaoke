package com.karaokeflow.core.audio.decode

import java.io.File

/**
 * Decodes any supported audio format to PCM WAV files required by the processing pipeline.
 *
 * All implementations must:
 * - Run on Dispatchers.IO (file I/O bound)
 * - Not load the entire audio file into heap memory (stream via FFmpeg subprocess)
 * - Produce output files at the exact sample rates required by downstream consumers
 */
interface AudioDecoder {

    /**
     * Decode [sourceFile] into two WAV output files.
     *
     * @param sourceFile Input audio in any supported format (MP3, AAC, FLAC, WAV, OGG, M4A)
     * @param outputDir Directory where output WAV files will be written
     * @return [DecodeResult] containing paths to both output files
     * @throws AudioDecodeException if the format is unsupported or decoding fails
     */
    suspend fun decode(sourceFile: File, outputDir: File): DecodeResult
}

data class DecodeResult(
    /** 44.1kHz stereo WAV — input for stem separation */
    val stereoWavFile: File,
    /** 16kHz mono WAV — input for Whisper transcription */
    val whisperWavFile: File,
    val durationMs: Long,
    val originalSampleRate: Int,
)

class AudioDecodeException(
    message: String,
    cause: Throwable? = null,
    val isUnsupportedFormat: Boolean = false,
) : Exception(message, cause)
