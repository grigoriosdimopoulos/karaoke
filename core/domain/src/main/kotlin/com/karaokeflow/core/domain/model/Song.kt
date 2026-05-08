package com.karaokeflow.core.domain.model

data class Song(
    val songId: String,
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
    val processingStatus: ProcessingStatus,
    val thumbnailPath: String?,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val lastPlayedAtMs: Long?,
    val playCount: Int,
    val isFavorite: Boolean,
    val userNotes: String?,
)

enum class ProcessingStatus {
    UNPROCESSED,
    QUEUED,
    PROCESSING,
    COMPLETED,
    FAILED,
}
