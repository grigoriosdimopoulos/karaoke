package com.karaokeflow.core.domain.repository

import com.karaokeflow.core.domain.model.Song
import kotlinx.coroutines.flow.Flow
import java.io.File

interface SongRepository {

    fun observeAll(): Flow<List<Song>>

    fun observeById(songId: String): Flow<Song?>

    suspend fun getById(songId: String): Song?

    suspend fun getByFileHash(fileHash: String): Song?

    suspend fun save(song: Song)

    suspend fun updateProcessingStatus(songId: String, status: com.karaokeflow.core.domain.model.ProcessingStatus)

    suspend fun incrementPlayCount(songId: String)

    suspend fun toggleFavorite(songId: String)

    suspend fun delete(songId: String)

    suspend fun importFromFile(sourceFile: File): Song
}
