package com.karaokeflow.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "lyrics",
    foreignKeys = [
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["songId"],
            childColumns = ["songId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index(value = ["songId", "lineIndex"]),
        Index(value = ["startMs"]),
    ]
)
data class LyricEntity(
    @PrimaryKey val lyricId: String,
    val songId: String,
    val lineIndex: Int,
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val wordTimingsJson: String,
    val confidenceScore: Float,
    val isEdited: Boolean = false,
    val editedAtMs: Long?,
    val transcriptionModelVersion: String,
    val alignmentModelVersion: String,
)
