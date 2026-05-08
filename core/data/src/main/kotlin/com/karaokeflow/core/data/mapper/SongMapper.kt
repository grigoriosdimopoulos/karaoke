package com.karaokeflow.core.data.mapper

import com.karaokeflow.core.database.entity.SongEntity
import com.karaokeflow.core.domain.model.ProcessingStatus
import com.karaokeflow.core.domain.model.Song
import javax.inject.Inject

class SongMapper @Inject constructor() {

    fun toDomain(entity: SongEntity): Song = Song(
        songId = entity.songId,
        title = entity.title,
        artist = entity.artist,
        album = entity.album,
        durationMs = entity.durationMs,
        filePath = entity.filePath,
        fileHash = entity.fileHash,
        fileSizeBytes = entity.fileSizeBytes,
        mimeType = entity.mimeType,
        sampleRate = entity.sampleRate,
        channelCount = entity.channelCount,
        bitRate = entity.bitRate,
        processingStatus = ProcessingStatus.valueOf(entity.processingStatus),
        thumbnailPath = entity.thumbnailPath,
        createdAtMs = entity.createdAtMs,
        updatedAtMs = entity.updatedAtMs,
        lastPlayedAtMs = entity.lastPlayedAtMs,
        playCount = entity.playCount,
        isFavorite = entity.isFavorite,
        userNotes = entity.userNotes,
    )

    fun toEntity(domain: Song): SongEntity = SongEntity(
        songId = domain.songId,
        title = domain.title,
        artist = domain.artist,
        album = domain.album,
        durationMs = domain.durationMs,
        filePath = domain.filePath,
        fileHash = domain.fileHash,
        fileSizeBytes = domain.fileSizeBytes,
        mimeType = domain.mimeType,
        sampleRate = domain.sampleRate,
        channelCount = domain.channelCount,
        bitRate = domain.bitRate,
        processingStatus = domain.processingStatus.name,
        thumbnailPath = domain.thumbnailPath,
        createdAtMs = domain.createdAtMs,
        updatedAtMs = domain.updatedAtMs,
        lastPlayedAtMs = domain.lastPlayedAtMs,
        playCount = domain.playCount,
        isFavorite = domain.isFavorite,
        userNotes = domain.userNotes,
    )
}
