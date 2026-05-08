package com.karaokeflow.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.karaokeflow.core.database.entity.ProcessingJobEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProcessingJobDao {

    @Query("SELECT * FROM processing_jobs WHERE songId = :songId ORDER BY createdAtMs DESC LIMIT 1")
    fun observeLatestJobForSong(songId: String): Flow<ProcessingJobEntity?>

    @Query("SELECT * FROM processing_jobs WHERE status NOT IN ('COMPLETED', 'FAILED', 'CANCELLED')")
    fun observeActiveJobs(): Flow<List<ProcessingJobEntity>>

    @Query("SELECT * FROM processing_jobs WHERE jobId = :jobId")
    suspend fun getById(jobId: String): ProcessingJobEntity?

    @Query("SELECT * FROM processing_jobs WHERE status NOT IN ('COMPLETED', 'FAILED', 'CANCELLED')")
    suspend fun getActiveJobs(): List<ProcessingJobEntity>

    @Upsert
    suspend fun upsert(job: ProcessingJobEntity)

    @Query("""
        UPDATE processing_jobs
        SET status = :status, currentStage = :stage, progressPercent = :progress
        WHERE jobId = :jobId
    """)
    suspend fun updateProgress(jobId: String, status: String, stage: String, progress: Int)

    @Query("""
        UPDATE processing_jobs
        SET separationProgressPercent = :progress
        WHERE jobId = :jobId
    """)
    suspend fun updateSeparationProgress(jobId: String, progress: Int)

    @Query("""
        UPDATE processing_jobs
        SET transcriptionProgressPercent = :progress
        WHERE jobId = :jobId
    """)
    suspend fun updateTranscriptionProgress(jobId: String, progress: Int)

    @Query("""
        UPDATE processing_jobs
        SET status = 'FAILED', errorCode = :code, errorMessage = :message, completedAtMs = :now
        WHERE jobId = :jobId
    """)
    suspend fun markFailed(jobId: String, code: String, message: String, now: Long)

    @Query("""
        UPDATE processing_jobs
        SET status = 'COMPLETED', progressPercent = 100, completedAtMs = :now
        WHERE jobId = :jobId
    """)
    suspend fun markCompleted(jobId: String, now: Long)

    @Query("UPDATE processing_jobs SET status = 'CANCELLED' WHERE jobId = :jobId")
    suspend fun markCancelled(jobId: String)
}
