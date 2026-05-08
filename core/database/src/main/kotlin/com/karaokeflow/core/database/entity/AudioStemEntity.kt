package com.karaokeflow.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "audio_stems",
    foreignKeys = [
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["songId"],
            childColumns = ["songId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index(value = ["songId", "stemType"], unique = true),
    ]
)
data class AudioStemEntity(
    @PrimaryKey val stemId: String,
    val songId: String,
    val stemType: String,
    val filePath: String,
    val fileSizeBytes: Long,
    val sampleRate: Int,
    val channelCount: Int,
    val durationMs: Long,
    val peakAmplitude: Float,
    val rmsLevel: Float,
    val modelVersion: String,
    val createdAtMs: Long,
)
