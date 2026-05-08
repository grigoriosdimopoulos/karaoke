package com.karaokeflow.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.karaokeflow.core.database.entity.LyricEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LyricDao {

    @Query("SELECT * FROM lyrics WHERE songId = :songId ORDER BY lineIndex ASC")
    fun observeBySongId(songId: String): Flow<List<LyricEntity>>

    @Query("SELECT * FROM lyrics WHERE songId = :songId ORDER BY lineIndex ASC")
    suspend fun getBySongId(songId: String): List<LyricEntity>

    @Query("""
        SELECT * FROM lyrics
        WHERE songId = :songId AND startMs <= :positionMs AND endMs > :positionMs
        ORDER BY lineIndex ASC
        LIMIT 1
    """)
    suspend fun getActiveAt(songId: String, positionMs: Long): LyricEntity?

    @Upsert
    suspend fun upsert(lyric: LyricEntity)

    @Upsert
    suspend fun upsertAll(lyrics: List<LyricEntity>)

    @Query("DELETE FROM lyrics WHERE songId = :songId")
    suspend fun deleteBySongId(songId: String)
}
