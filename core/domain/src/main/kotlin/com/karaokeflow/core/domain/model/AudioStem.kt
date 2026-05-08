package com.karaokeflow.core.domain.model

data class AudioStem(
    val stemId: String,
    val songId: String,
    val stemType: StemType,
    val filePath: String,
    val fileSizeBytes: Long,
    val sampleRate: Int,
    val channelCount: Int,
    val durationMs: Long,
    val peakAmplitude: Float,
    val rmsLevel: Float,
    val modelVersion: String,
    val createdAtMs: Long,
)

enum class StemType {
    VOCAL,
    INSTRUMENTAL,
    // Reserved for 4-stem future support:
    DRUMS,
    BASS,
}
