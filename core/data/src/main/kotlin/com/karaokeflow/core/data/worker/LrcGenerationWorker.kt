package com.karaokeflow.core.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.karaokeflow.core.common.constant.AppConstants
import com.karaokeflow.core.common.util.UuidGenerator
import com.karaokeflow.core.database.dao.CachedOutputDao
import com.karaokeflow.core.database.dao.LyricDao
import com.karaokeflow.core.database.dao.ProcessingJobDao
import com.karaokeflow.core.database.dao.SongDao
import com.karaokeflow.core.database.entity.CacheOutputType
import com.karaokeflow.core.database.entity.CachedOutputEntity
import com.karaokeflow.core.domain.model.AlignedLyrics
import com.karaokeflow.core.ml.alignment.LyricAligner
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File

@HiltWorker
class LrcGenerationWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val lyricAligner: LyricAligner,
    private val lyricDao: LyricDao,
    private val songDao: SongDao,
    private val processingJobDao: ProcessingJobDao,
    private val cachedOutputDao: CachedOutputDao,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val songId = inputData.getString(AppConstants.WORKER_KEY_SONG_ID)
            ?: return Result.failure(failureData("Missing songId"))
        val jobId = inputData.getString(AppConstants.WORKER_KEY_JOB_ID)
            ?: return Result.failure(failureData("Missing jobId"))
        val alignedLyricsJsonPath = inputData.getString(AppConstants.WORKER_KEY_ALIGNED_LYRICS_JSON_PATH)
            ?: return Result.failure(failureData("Missing aligned lyrics JSON path"))

        return try {
            withContext(Dispatchers.IO) {
                processingJobDao.updateProgress(jobId, "LRC_GENERATION", "LRC_GENERATION", 0)

                val alignedLyrics = Json.decodeFromString<AlignedLyrics>(
                    File(alignedLyricsJsonPath).readText()
                )

                val lrcContent = lyricAligner.toLrcString(alignedLyrics, wordLevel = true)
                val lrcFile = File(
                    applicationContext.filesDir,
                    "${AppConstants.STORAGE_LRC_DIR}/${songId}.lrc"
                ).also { it.parentFile?.mkdirs() }
                lrcFile.writeText(lrcContent)

                // Persist LRC file reference
                cachedOutputDao.upsert(
                    CachedOutputEntity(
                        cacheId = UuidGenerator.generate(),
                        songId = songId,
                        outputType = CacheOutputType.LRC_FILE.name,
                        filePath = lrcFile.absolutePath,
                        dataBlob = null,
                        checksum = lrcContent.hashCode().toString(),
                        sizeBytes = lrcFile.length(),
                        modelPipelineVersion = "1.0.0",
                        createdAtMs = System.currentTimeMillis(),
                        lastAccessedAtMs = System.currentTimeMillis(),
                    )
                )

                // Mark song and job as complete
                songDao.updateProcessingStatus(songId, "COMPLETED", System.currentTimeMillis())
                processingJobDao.markCompleted(jobId, System.currentTimeMillis())

                Result.success(
                    workDataOf(
                        AppConstants.WORKER_KEY_LRC_FILE_PATH to lrcFile.absolutePath,
                        AppConstants.WORKER_KEY_JOB_ID to jobId,
                        AppConstants.WORKER_KEY_SONG_ID to songId,
                    )
                )
            }
        } catch (e: Exception) {
            Timber.e(e, "LRC generation failed for song $songId")
            if (runAttemptCount < AppConstants.MAX_WORKER_RETRIES) Result.retry()
            else {
                processingJobDao.markFailed(jobId, "LRC_FAILED", e.message ?: "LRC generation error", System.currentTimeMillis())
                Result.failure(failureData("LRC_FAILED"))
            }
        }
    }

    private fun failureData(message: String): Data =
        workDataOf(AppConstants.WORKER_KEY_ERROR_CODE to message)
}
