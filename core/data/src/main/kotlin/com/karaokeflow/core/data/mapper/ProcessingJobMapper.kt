package com.karaokeflow.core.data.mapper

import com.karaokeflow.core.database.entity.ProcessingJobEntity
import com.karaokeflow.core.domain.model.ProcessingJob
import com.karaokeflow.core.domain.model.ProcessingJobStatus
import com.karaokeflow.core.domain.model.ProcessingStage
import javax.inject.Inject

class ProcessingJobMapper @Inject constructor() {

    fun toDomain(entity: ProcessingJobEntity): ProcessingJob = ProcessingJob(
        jobId = entity.jobId,
        songId = entity.songId,
        workManagerJobId = entity.workManagerJobId,
        status = ProcessingJobStatus.valueOf(entity.status),
        currentStage = ProcessingStage.valueOf(entity.currentStage),
        progressPercent = entity.progressPercent,
        decodeProgressPercent = entity.decodeProgressPercent,
        separationProgressPercent = entity.separationProgressPercent,
        transcriptionProgressPercent = entity.transcriptionProgressPercent,
        alignmentProgressPercent = entity.alignmentProgressPercent,
        errorCode = entity.errorCode,
        errorMessage = entity.errorMessage,
        retryCount = entity.retryCount,
        maxRetries = entity.maxRetries,
        createdAtMs = entity.createdAtMs,
        startedAtMs = entity.startedAtMs,
        completedAtMs = entity.completedAtMs,
        estimatedRemainingMs = entity.estimatedRemainingMs,
        workerVersion = entity.workerVersion,
    )
}
