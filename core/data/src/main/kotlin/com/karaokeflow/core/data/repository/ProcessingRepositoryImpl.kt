package com.karaokeflow.core.data.repository

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.karaokeflow.core.common.constant.AppConstants
import com.karaokeflow.core.common.util.UuidGenerator
import com.karaokeflow.core.data.mapper.ProcessingJobMapper
import com.karaokeflow.core.data.worker.AlignmentWorker
import com.karaokeflow.core.data.worker.DecodeWorker
import com.karaokeflow.core.data.worker.LrcGenerationWorker
import com.karaokeflow.core.data.worker.StemSeparationWorker
import com.karaokeflow.core.data.worker.TranscriptionWorker
import com.karaokeflow.core.database.dao.ProcessingJobDao
import com.karaokeflow.core.database.entity.ProcessingJobEntity
import com.karaokeflow.core.domain.model.ProcessingJob
import com.karaokeflow.core.domain.model.ProcessingJobStatus
import com.karaokeflow.core.domain.model.ProcessingStage
import com.karaokeflow.core.domain.repository.ProcessingRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class ProcessingRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val processingJobDao: ProcessingJobDao,
    private val processingJobMapper: ProcessingJobMapper,
) : ProcessingRepository {

    private val workManager = WorkManager.getInstance(context)

    override fun observeJobBySongId(songId: String): Flow<ProcessingJob?> =
        processingJobDao.observeLatestJobForSong(songId).map { it?.let(processingJobMapper::toDomain) }

    override fun observeActiveJobs(): Flow<List<ProcessingJob>> =
        processingJobDao.observeActiveJobs().map { entities -> entities.map(processingJobMapper::toDomain) }

    override suspend fun getJobById(jobId: String): ProcessingJob? =
        processingJobDao.getById(jobId)?.let(processingJobMapper::toDomain)

    override suspend fun enqueueProcessingChain(songId: String): String {
        val jobId = UuidGenerator.generate()
        val now = System.currentTimeMillis()

        val jobEntity = ProcessingJobEntity(
            jobId = jobId,
            songId = songId,
            workManagerJobId = jobId,
            status = ProcessingJobStatus.QUEUED.name,
            currentStage = ProcessingStage.IDLE.name,
            progressPercent = 0,
            decodeProgressPercent = 0,
            separationProgressPercent = 0,
            transcriptionProgressPercent = 0,
            alignmentProgressPercent = 0,
            errorCode = null,
            errorMessage = null,
            retryCount = 0,
            maxRetries = AppConstants.MAX_WORKER_RETRIES,
            createdAtMs = now,
            startedAtMs = null,
            completedAtMs = null,
            estimatedRemainingMs = null,
            workerVersion = AppConstants.WORKER_VERSION,
        )
        processingJobDao.upsert(jobEntity)

        val commonInput = workDataOf(
            AppConstants.WORKER_KEY_SONG_ID to songId,
            AppConstants.WORKER_KEY_JOB_ID to jobId,
        )

        val heavyConstraints = Constraints.Builder()
            .setRequiresStorageNotLow(true)
            .setRequiresBatteryNotLow(true)
            .build()

        val decodeRequest = OneTimeWorkRequestBuilder<DecodeWorker>()
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .setInputData(commonInput)
            .setConstraints(Constraints.Builder().setRequiresStorageNotLow(true).build())
            .addTag(AppConstants.WORKMANAGER_TAG_PROCESSING)
            .addTag("${AppConstants.WORKMANAGER_TAG_JOB_PREFIX}$jobId")
            .build()

        val separationRequest = OneTimeWorkRequestBuilder<StemSeparationWorker>()
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .setConstraints(heavyConstraints)
            .addTag(AppConstants.WORKMANAGER_TAG_PROCESSING)
            .addTag("${AppConstants.WORKMANAGER_TAG_JOB_PREFIX}$jobId")
            .build()

        val transcriptionRequest = OneTimeWorkRequestBuilder<TranscriptionWorker>()
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .setConstraints(heavyConstraints)
            .addTag(AppConstants.WORKMANAGER_TAG_PROCESSING)
            .addTag("${AppConstants.WORKMANAGER_TAG_JOB_PREFIX}$jobId")
            .build()

        val alignmentRequest = OneTimeWorkRequestBuilder<AlignmentWorker>()
            .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.SECONDS)
            .addTag(AppConstants.WORKMANAGER_TAG_PROCESSING)
            .build()

        val lrcRequest = OneTimeWorkRequestBuilder<LrcGenerationWorker>()
            .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.SECONDS)
            .addTag(AppConstants.WORKMANAGER_TAG_PROCESSING)
            .build()

        workManager
            .beginUniqueWork(
                "${AppConstants.WORKMANAGER_UNIQUE_WORK_PREFIX}$songId",
                ExistingWorkPolicy.KEEP,
                decodeRequest,
            )
            .then(separationRequest)
            .then(transcriptionRequest)
            .then(alignmentRequest)
            .then(lrcRequest)
            .enqueue()

        return jobId
    }

    override suspend fun cancelJob(jobId: String) {
        workManager.cancelAllWorkByTag("${AppConstants.WORKMANAGER_TAG_JOB_PREFIX}$jobId")
        processingJobDao.markCancelled(jobId)
    }

    override suspend fun retryJob(jobId: String) {
        val job = processingJobDao.getById(jobId) ?: return
        enqueueProcessingChain(job.songId)
    }

    override suspend fun updateJobStatus(jobId: String, status: ProcessingJobStatus, progressPercent: Int) =
        processingJobDao.updateProgress(jobId, status.name, status.name, progressPercent)

    override suspend fun markJobFailed(jobId: String, errorCode: String, errorMessage: String) =
        processingJobDao.markFailed(jobId, errorCode, errorMessage, System.currentTimeMillis())

    override suspend fun cleanupFailedJob(jobId: String, songId: String) {
        workManager.cancelAllWorkByTag("${AppConstants.WORKMANAGER_TAG_JOB_PREFIX}$jobId")
        processingJobDao.markFailed(jobId, "CANCELLED", "Cleaned up by user", System.currentTimeMillis())
    }
}
