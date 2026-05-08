package com.karaokeflow.core.data.worker

import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.karaokeflow.core.common.constant.AppConstants
import com.karaokeflow.core.database.dao.AudioStemDao
import com.karaokeflow.core.database.dao.CachedOutputDao
import com.karaokeflow.core.database.dao.ProcessingJobDao
import com.karaokeflow.core.database.entity.AudioStemEntity
import com.karaokeflow.core.database.entity.CacheOutputType
import com.karaokeflow.core.ml.separation.StemSeparationException
import com.karaokeflow.core.ml.separation.StemSeparator
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import javax.inject.Named

@HiltWorker
class StemSeparationWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val stemSeparator: StemSeparator,
    private val processingJobDao: ProcessingJobDao,
    private val audioStemDao: AudioStemDao,
    private val cachedOutputDao: CachedOutputDao,
    @Named("MlInference") private val mlDispatcher: CoroutineDispatcher,
) : CoroutineWorker(context, params) {

    private val thermalManager by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            applicationContext.getSystemService(PowerManager::class.java)
        } else null
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        val notification = NotificationCompat.Builder(applicationContext, AppConstants.NOTIFICATION_CHANNEL_PROCESSING)
            .setContentTitle("Separating vocals")
            .setContentText("Processing your song…")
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
        val decodedWavPath = inputData.getString(AppConstants.WORKER_KEY_DECODED_WAV_PATH)
            ?: return Result.failure(failureData("Missing decoded WAV path"))

        setForeground(getForegroundInfo())

        return try {
            withContext(mlDispatcher) {
                processingJobDao.updateProgress(jobId, "SEPARATING", "STEM_SEPARATION", 0)

                val inputFile = File(decodedWavPath)
                var vocalPath: String? = null
                var instrumentalPath: String? = null

                stemSeparator.separate(inputFile, jobId)
                    .onEach { progress ->
                        when (progress) {
                            is StemSeparator.SeparationProgress.InProgress -> {
                                val pct = (progress.percentComplete * 100).toInt()
                                processingJobDao.updateSeparationProgress(jobId, pct)
                            }
                            is StemSeparator.SeparationProgress.Completed -> {
                                vocalPath = progress.result.vocalFile.absolutePath
                                instrumentalPath = progress.result.instrumentalFile.absolutePath
                            }
                            is StemSeparator.SeparationProgress.Failed -> {
                                throw progress.cause
                            }
                        }
                    }.collect()

                processingJobDao.updateProgress(jobId, "SEPARATING", "STEM_SEPARATION", 100)

                Result.success(
                    workDataOf(
                        AppConstants.WORKER_KEY_VOCAL_PATH to requireNotNull(vocalPath),
                        AppConstants.WORKER_KEY_INSTRUMENTAL_PATH to requireNotNull(instrumentalPath),
                        AppConstants.WORKER_KEY_WHISPER_WAV_PATH to inputData.getString(AppConstants.WORKER_KEY_WHISPER_WAV_PATH),
                        AppConstants.WORKER_KEY_JOB_ID to jobId,
                        AppConstants.WORKER_KEY_SONG_ID to songId,
                    )
                )
            }
        } catch (e: OutOfMemoryError) {
            Timber.e(e, "OOM during stem separation for song $songId")
            processingJobDao.markFailed(jobId, "OUT_OF_MEMORY", "Device ran out of memory", System.currentTimeMillis())
            Result.failure(failureData("OUT_OF_MEMORY"))
        } catch (e: StemSeparationException) {
            Timber.e(e, "Stem separation failed for song $songId (recoverable=${e.isRecoverable})")
            if (e.isRecoverable && runAttemptCount < AppConstants.MAX_WORKER_RETRIES) {
                processingJobDao.updateProgress(jobId, "QUEUED", "STEM_SEPARATION", 0)
                Result.retry()
            } else {
                processingJobDao.markFailed(jobId, "SEPARATION_FAILED", e.message ?: "Separation error", System.currentTimeMillis())
                Result.failure(failureData("SEPARATION_FAILED"))
            }
        } catch (e: Exception) {
            Timber.e(e, "Unexpected error in StemSeparationWorker for song $songId")
            processingJobDao.markFailed(jobId, "UNKNOWN", e.message ?: "Unknown error", System.currentTimeMillis())
            Result.failure(failureData("UNKNOWN"))
        }
    }

    private fun failureData(message: String): Data =
        workDataOf(AppConstants.WORKER_KEY_ERROR_CODE to message)
}
