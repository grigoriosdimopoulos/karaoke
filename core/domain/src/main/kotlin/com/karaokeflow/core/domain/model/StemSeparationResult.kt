package com.karaokeflow.core.domain.model

import java.io.File

data class StemSeparationResult(
    val vocalFile: File,
    val instrumentalFile: File,
    val durationMs: Long,
    val modelVersion: String,
    val processingTimeMs: Long,
)

data class TranscriptionResult(
    val segments: List<TranscriptionSegment>,
    val detectedLanguage: String,
    val confidenceScore: Float,
)

data class TranscriptionSegment(
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val words: List<WordTiming>,
    val confidence: Float,
)

data class AlignedLyrics(
    val lines: List<LrcLine>,
    val totalDurationMs: Long,
    val language: String,
    val wordLevelAvailable: Boolean,
)

data class LrcLine(
    val timestampMs: Long,
    val text: String,
    val words: List<LrcWord>,
)

data class LrcWord(
    val word: String,
    val startMs: Long,
    val endMs: Long,
)

data class StemMix(
    val vocalVolume: Float = 1.0f,
    val instrumentalVolume: Float = 1.0f,
)
