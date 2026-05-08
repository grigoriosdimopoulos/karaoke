package com.karaokeflow.core.domain.repository

import com.karaokeflow.core.domain.model.Lyric
import kotlinx.coroutines.flow.Flow

interface LyricRepository {

    fun observeBySongId(songId: String): Flow<List<Lyric>>

    suspend fun getBySongId(songId: String): List<Lyric>

    suspend fun getActiveLyricAt(songId: String, positionMs: Long): Lyric?

    suspend fun saveAll(lyrics: List<Lyric>)

    suspend fun updateLyric(lyric: Lyric)

    suspend fun deleteAll(songId: String)

    suspend fun exportToLrc(songId: String, wordLevel: Boolean = true): String
}
