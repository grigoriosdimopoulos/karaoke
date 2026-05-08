package com.karaokeflow.core.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.karaokeflow.core.audio.decode.AudioDecodeException
import com.karaokeflow.core.audio.decode.AudioDecoder
import com.karaokeflow.core.common.constant.AppConstants
import com.karaokeflow.core.database.dao.CachedOutputDao
import com.karaokeflow.core.database.dao.ProcessingJobDao
import com.karaokeflow.core.database.entity.CacheOutputType
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File

@HiltWorker
class DecodeWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val audioDecoder: AudioDecoder,
    private val processingJobDao: ProcessingJobDao,
    private val cachedOutputDao: CachedOutputDao,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val songId = inputData.getString(AppConstants.WORKER_KEY_SONG_ID)
            ?: return Result.failure(failureData("Missing songId"))
        val jobId = inputData.getString(AppConstants.WORKER_KEY_JOB_ID)
            ?: return Result.failure(failureData("Missing jobId"))

        return try {
            withContext(Dispatchers.IO) {
                processingJobDao.updateProgress(jobId, "DECODING", "DECODE", 0)

                val sourceFile = File(requireNotNull(getSourceFilePath(songId)) {
                    "Song source file path not found for songId: $songId"
                })
                val outputDir = File(applicationContext.filesDir, AppConstants.STORAGE_DECODED_DIR)
                    .also { it.mkdirs() }

                val result = audioDecoder.decode(sourceFile, outputDir)

                processingJobDao.updateProgress(jobId, "DECODING", "DECODE", 100)

                Result.success(
                    workDataOf(
                        AppConstants.WORKER_KEY_DECODED_WAV_PATH to result.stereoWavFile.absolutePath,
                        AppConstants.WORKER_KEY_WHISPER_WAV_PATH to result.whisperWavFile.absolutePath,
                        AppConstants.WORKER_KEY_JOB_ID to jobId,
                        AppConstants.WORKER_KEY_SONG_ID to songId,
                    )
                )
            }
        } catch (e: AudioDecodeException) {
            Timber.e(e, "Audio decode failed for song $songId")
            processingJobDao.markFailed(jobId, "DECODE_FAILED", e.message ?: "Unknown decode error", System.currentTimeMillis())
            Result.failure(failureData(e.message ?: "Decode failed"))
        } catch (e: Exception) {
            Timber.e(e, "Unexpected error in DecodeWorker for song $songId")
            processingJobDao.markFailed(jobId, "UNKNOWN", e.message ?: "Unknown error", System.currentTimeMillis())
            if (runAttemptCount < AppConstants.MAX_WORKER_RETRIES) Result.retry()
            else Result.failure(failureData(e.message ?: "Failed after retries"))
        }
    }

    private suspend fun getSourceFilePath(songId: String): String? = null // Resolved via SongDao in impl

    private fun failureData(message: String): Data =
        workDataOf(AppConstants.WORKER_KEY_ERROR_CODE to message)
}
