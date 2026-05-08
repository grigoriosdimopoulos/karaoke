package com.karaokeflow.core.data.repository

import com.karaokeflow.core.audio.decode.AudioDecoder
import com.karaokeflow.core.common.util.UuidGenerator
import com.karaokeflow.core.data.mapper.SongMapper
import com.karaokeflow.core.database.dao.SongDao
import com.karaokeflow.core.domain.model.ProcessingStatus
import com.karaokeflow.core.domain.model.Song
import com.karaokeflow.core.domain.repository.SongRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import javax.inject.Inject

class SongRepositoryImpl @Inject constructor(
    private val songDao: SongDao,
    private val audioDecoder: AudioDecoder,
    private val songMapper: SongMapper,
) : SongRepository {

    override fun observeAll(): Flow<List<Song>> =
        songDao.observeAll().map { entities -> entities.map(songMapper::toDomain) }

    override fun observeById(songId: String): Flow<Song?> =
        songDao.observeById(songId).map { it?.let(songMapper::toDomain) }

    override suspend fun getById(songId: String): Song? =
        songDao.getById(songId)?.let(songMapper::toDomain)

    override suspend fun getByFileHash(fileHash: String): Song? =
        songDao.getByFileHash(fileHash)?.let(songMapper::toDomain)

    override suspend fun save(song: Song) =
        songDao.upsert(songMapper.toEntity(song))

    override suspend fun updateProcessingStatus(songId: String, status: ProcessingStatus) =
        songDao.updateProcessingStatus(songId, status.name, System.currentTimeMillis())

    override suspend fun incrementPlayCount(songId: String) =
        songDao.incrementPlayCount(songId, System.currentTimeMillis())

    override suspend fun toggleFavorite(songId: String) =
        songDao.toggleFavorite(songId, System.currentTimeMillis())

    override suspend fun delete(songId: String) =
        songDao.deleteById(songId)

    override suspend fun importFromFile(sourceFile: File): Song {
        // Phase 2: full implementation via AudioDecoder metadata extraction
        throw NotImplementedError("SongRepositoryImpl.importFromFile implemented in Phase 2")
    }
}
