package com.karaokeflow.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "songs",
    indices = [
        Index(value = ["fileHash"], unique = true),
        Index(value = ["createdAtMs"]),
        Index(value = ["processingStatus"]),
    ]
)
data class SongEntity(
    @PrimaryKey val songId: String,
    val title: String,
    val artist: String?,
    val album: String?,
    val durationMs: Long,
    val filePath: String,
    val fileHash: String,
    val fileSizeBytes: Long,
    val mimeType: String,
    val sampleRate: Int,
    val channelCount: Int,
    val bitRate: Int,
    val processingStatus: String,
    val thumbnailPath: String?,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val lastPlayedAtMs: Long?,
    val playCount: Int = 0,
    val isFavorite: Boolean = false,
    val userNotes: String?,
)
