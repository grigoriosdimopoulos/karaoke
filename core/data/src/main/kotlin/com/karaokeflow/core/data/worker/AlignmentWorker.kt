package com.karaokeflow.core.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.karaokeflow.core.common.constant.AppConstants
import com.karaokeflow.core.database.dao.ProcessingJobDao
import com.karaokeflow.core.domain.model.TranscriptionResult
import com.karaokeflow.core.ml.alignment.LyricAligner
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File

@HiltWorker
class AlignmentWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val lyricAligner: LyricAligner,
    private val processingJobDao: ProcessingJobDao,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val songId = inputData.getString(AppConstants.WORKER_KEY_SONG_ID)
            ?: return Result.failure(failureData("Missing songId"))
        val jobId = inputData.getString(AppConstants.WORKER_KEY_JOB_ID)
            ?: return Result.failure(failureData("Missing jobId"))
        val transcriptionJsonPath = inputData.getString(AppConstants.WORKER_KEY_TRANSCRIPTION_JSON_PATH)
            ?: return Result.failure(failureData("Missing transcription JSON path"))
        val vocalPath = inputData.getString(AppConstants.WORKER_KEY_VOCAL_PATH)

        return try {
            withContext(Dispatchers.Default) {
                processingJobDao.updateProgress(jobId, "ALIGNING", "ALIGNMENT", 0)

                val transcriptionResult = Json.decodeFromString<TranscriptionResult>(
                    File(transcriptionJsonPath).readText()
                )
                val vocalFile = vocalPath?.let { File(it) }

                val alignedLyrics = lyricAligner.align(
                    segments = transcriptionResult.segments,
                    vocalFile = vocalFile,
                    refineWithAudio = vocalFile != null,
                )

                val outputFile = File(
                    applicationContext.filesDir,
                    "alignment/${songId}_aligned.json"
                ).also { it.parentFile?.mkdirs() }
                outputFile.writeText(Json.encodeToString(alignedLyrics))

                processingJobDao.updateProgress(jobId, "ALIGNING", "ALIGNMENT", 100)

                Result.success(
                    workDataOf(
                        AppConstants.WORKER_KEY_ALIGNED_LYRICS_JSON_PATH to outputFile.absolutePath,
                        AppConstants.WORKER_KEY_JOB_ID to jobId,
                        AppConstants.WORKER_KEY_SONG_ID to songId,
                    )
                )
            }
        } catch (e: Exception) {
            Timber.e(e, "Alignment failed for song $songId")
            if (runAttemptCount < AppConstants.MAX_WORKER_RETRIES) Result.retry()
            else {
                processingJobDao.markFailed(jobId, "ALIGNMENT_FAILED", e.message ?: "Alignment error", System.currentTimeMillis())
                Result.failure(failureData("ALIGNMENT_FAILED"))
            }
        }
    }

    private fun failureData(message: String): Data =
        workDataOf(AppConstants.WORKER_KEY_ERROR_CODE to message)
}
