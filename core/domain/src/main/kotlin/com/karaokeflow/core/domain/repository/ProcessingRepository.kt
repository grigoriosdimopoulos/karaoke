package com.karaokeflow.core.domain.repository

import com.karaokeflow.core.domain.model.ProcessingJob
import com.karaokeflow.core.domain.model.ProcessingJobStatus
import kotlinx.coroutines.flow.Flow

interface ProcessingRepository {

    fun observeJobBySongId(songId: String): Flow<ProcessingJob?>

    fun observeActiveJobs(): Flow<List<ProcessingJob>>

    suspend fun getJobById(jobId: String): ProcessingJob?

    suspend fun enqueueProcessingChain(songId: String): String

    suspend fun cancelJob(jobId: String)

    suspend fun retryJob(jobId: String)

    suspend fun updateJobStatus(
        jobId: String,
        status: ProcessingJobStatus,
        progressPercent: Int,
    )

    suspend fun markJobFailed(
        jobId: String,
        errorCode: String,
        errorMessage: String,
    )

    suspend fun cleanupFailedJob(jobId: String, songId: String)
}
