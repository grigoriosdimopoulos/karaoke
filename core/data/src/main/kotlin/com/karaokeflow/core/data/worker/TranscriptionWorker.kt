package com.karaokeflow.core.data.worker

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.karaokeflow.core.common.constant.AppConstants
import com.karaokeflow.core.database.dao.ProcessingJobDao
import com.karaokeflow.core.ml.transcription.TranscriptionException
import com.karaokeflow.core.ml.transcription.Transcriber
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File
import javax.inject.Named

@HiltWorker
class TranscriptionWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val transcriber: Transcriber,
    private val processingJobDao: ProcessingJobDao,
    @Named("MlInference") private val mlDispatcher: CoroutineDispatcher,
) : CoroutineWorker(context, params) {

    override suspend fun getForegroundInfo(): ForegroundInfo {
        val notification = NotificationCompat.Builder(applicationContext, AppConstants.NOTIFICATION_CHANNEL_PROCESSING)
            .setContentTitle("Transcribing lyrics")
            .setContentText("Recognizing words in your song…")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .setSilent(true)
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ForegroundInfo(
                AppConstants.NOTIFICATION_ID_PROCESSING,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_PROCESSING,
            )
        } else {
            ForegroundInfo(AppConstants.NOTIFICATION_ID_PROCESSING, notification)
        }
    }

    override suspend fun doWork(): Result {
        val songId = inputData.getString(AppConstants.WORKER_KEY_SONG_ID)
            ?: return Result.failure(failureData("Missing songId"))
        val jobId = inputData.getString(AppConstants.WORKER_KEY_JOB_ID)
            ?: return Result.failure(failureData("Missing jobId"))
        val whisperWavPath = inputData.getString(AppConstants.WORKER_KEY_WHISPER_WAV_PATH)
            ?: return Result.failure(failureData("Missing whisper WAV path"))

        setForeground(getForegroundInfo())

        return try {
            withContext(mlDispatcher) {
                processingJobDao.updateProgress(jobId, "TRANSCRIBING", "TRANSCRIPTION", 0)

                val whisperFile = File(whisperWavPath)
                var transcriptionJsonPath: String? = null

                transcriber.transcribe(whisperFile, jobId = jobId)
                    .onEach { progress ->
                        when (progress) {
                            is Transcriber.TranscriptionProgress.InProgress -> {
                                val pct = (progress.percentComplete * 100).toInt()
                                processingJobDao.updateTranscriptionProgress(jobId, pct)
                            }
                            is Transcriber.TranscriptionProgress.Completed -> {
                                val outputFile = File(
                                    applicationContext.filesDir,
                                    "transcriptions/${songId}_transcription.json"
                                ).also { it.parentFile?.mkdirs() }
                                outputFile.writeText(Json.encodeToString(progress.result))
                                transcriptionJsonPath = outputFile.absolutePath
                            }
                            is Transcriber.TranscriptionProgress.Failed -> throw progress.cause
                        }
                    }.collect()

                processingJobDao.updateProgress(jobId, "TRANSCRIBING", "TRANSCRIPTION", 100)

                Result.success(
                    workDataOf(
                        AppConstants.WORKER_KEY_TRANSCRIPTION_JSON_PATH to requireNotNull(transcriptionJsonPath),
                        AppConstants.WORKER_KEY_VOCAL_PATH to inputData.getString(AppConstants.WORKER_KEY_VOCAL_PATH),
                        AppConstants.WORKER_KEY_JOB_ID to jobId,
                        AppConstants.WORKER_KEY_SONG_ID to songId,
                    )
                )
            }
        } catch (e: OutOfMemoryError) {
            Timber.e(e, "OOM during transcription for song $songId")
            processingJobDao.markFailed(jobId, "OUT_OF_MEMORY", "Device ran out of memory", System.currentTimeMillis())
            Result.failure(failureData("OUT_OF_MEMORY"))
        } catch (e: TranscriptionException) {
            Timber.e(e, "Transcription failed for song $songId (recoverable=${e.isRecoverable})")
            if (e.isRecoverable && runAttemptCount < AppConstants.MAX_WORKER_RETRIES) {
                Result.retry()
            } else {
                processingJobDao.markFailed(jobId, "TRANSCRIPTION_FAILED", e.message ?: "Transcription error", System.currentTimeMillis())
                Result.failure(failureData("TRANSCRIPTION_FAILED"))
            }
        } catch (e: Exception) {
            Timber.e(e, "Unexpected error in TranscriptionWorker for song $songId")
            processingJobDao.markFailed(jobId, "UNKNOWN", e.message ?: "Unknown error", System.currentTimeMillis())
            Result.failure(failureData("UNKNOWN"))
        }
    }

    private fun failureData(message: String): Data =
        workDataOf(AppConstants.WORKER_KEY_ERROR_CODE to message)
}
