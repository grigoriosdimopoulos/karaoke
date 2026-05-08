package com.karaokeflow.core.data.repository

import com.karaokeflow.core.data.mapper.LyricMapper
import com.karaokeflow.core.database.dao.LyricDao
import com.karaokeflow.core.domain.model.Lyric
import com.karaokeflow.core.domain.repository.LyricRepository
import com.karaokeflow.core.ml.alignment.LyricAligner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class LyricRepositoryImpl @Inject constructor(
    private val lyricDao: LyricDao,
    private val lyricMapper: LyricMapper,
    private val lyricAligner: LyricAligner,
) : LyricRepository {

    override fun observeBySongId(songId: String): Flow<List<Lyric>> =
        lyricDao.observeBySongId(songId).map { entities -> entities.map(lyricMapper::toDomain) }

    override suspend fun getBySongId(songId: String): List<Lyric> =
        lyricDao.getBySongId(songId).map(lyricMapper::toDomain)

    override suspend fun getActiveLyricAt(songId: String, positionMs: Long): Lyric? =
        lyricDao.getActiveAt(songId, positionMs)?.let(lyricMapper::toDomain)

    override suspend fun saveAll(lyrics: List<Lyric>) =
        lyricDao.upsertAll(lyrics.map(lyricMapper::toEntity))

    override suspend fun updateLyric(lyric: Lyric) =
        lyricDao.upsert(lyricMapper.toEntity(lyric))

    override suspend fun deleteAll(songId: String) =
        lyricDao.deleteBySongId(songId)

    override suspend fun exportToLrc(songId: String, wordLevel: Boolean): String {
        // Phase 4 implementation: reconstruct AlignedLyrics from entities, then serialize
        throw NotImplementedError("LyricRepositoryImpl.exportToLrc implemented in Phase 4")
    }
}
