package com.karaokeflow.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "processing_jobs",
    foreignKeys = [
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["songId"],
            childColumns = ["songId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index(value = ["songId"]),
        Index(value = ["status"]),
        Index(value = ["workManagerJobId"], unique = true),
    ]
)
data class ProcessingJobEntity(
    @PrimaryKey val jobId: String,
    val songId: String,
    val workManagerJobId: String,
    val status: String,
    val currentStage: String,
    val progressPercent: Int,
    val decodeProgressPercent: Int,
    val separationProgressPercent: Int,
    val transcriptionProgressPercent: Int,
    val alignmentProgressPercent: Int,
    val errorCode: String?,
    val errorMessage: String?,
    val retryCount: Int = 0,
    val maxRetries: Int = 3,
    val createdAtMs: Long,
    val startedAtMs: Long?,
    val completedAtMs: Long?,
    val estimatedRemainingMs: Long?,
    val workerVersion: Int = 1,
)
