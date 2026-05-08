package com.karaokeflow.core.domain.model

data class ProcessingJob(
    val jobId: String,
    val songId: String,
    val workManagerJobId: String,
    val status: ProcessingJobStatus,
    val currentStage: ProcessingStage,
    val progressPercent: Int,
    val decodeProgressPercent: Int,
    val separationProgressPercent: Int,
    val transcriptionProgressPercent: Int,
    val alignmentProgressPercent: Int,
    val errorCode: String?,
    val errorMessage: String?,
    val retryCount: Int,
    val maxRetries: Int,
    val createdAtMs: Long,
    val startedAtMs: Long?,
    val completedAtMs: Long?,
    val estimatedRemainingMs: Long?,
    val workerVersion: Int,
)

enum class ProcessingJobStatus {
    QUEUED,
    DECODING,
    SEPARATING,
    TRANSCRIBING,
    ALIGNING,
    LRC_GENERATION,
    COMPLETED,
    FAILED,
    CANCELLED,
    PAUSED,
}

enum class ProcessingStage {
    IDLE,
    DECODE,
    STEM_SEPARATION,
    TRANSCRIPTION,
    ALIGNMENT,
    LRC_GENERATION,
}
