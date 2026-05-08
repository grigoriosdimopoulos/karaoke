package com.karaokeflow.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.karaokeflow.core.database.entity.SongEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SongDao {

    @Query("SELECT * FROM songs ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE songId = :songId")
    fun observeById(songId: String): Flow<SongEntity?>

    @Query("SELECT * FROM songs WHERE songId = :songId")
    suspend fun getById(songId: String): SongEntity?

    @Query("SELECT * FROM songs WHERE fileHash = :fileHash LIMIT 1")
    suspend fun getByFileHash(fileHash: String): SongEntity?

    @Upsert
    suspend fun upsert(song: SongEntity)

    @Query("UPDATE songs SET processingStatus = :status, updatedAtMs = :now WHERE songId = :songId")
    suspend fun updateProcessingStatus(songId: String, status: String, now: Long)

    @Query("UPDATE songs SET playCount = playCount + 1, lastPlayedAtMs = :now WHERE songId = :songId")
    suspend fun incrementPlayCount(songId: String, now: Long)

    @Query("UPDATE songs SET isFavorite = NOT isFavorite, updatedAtMs = :now WHERE songId = :songId")
    suspend fun toggleFavorite(songId: String, now: Long)

    @Query("DELETE FROM songs WHERE songId = :songId")
    suspend fun deleteById(songId: String)
}
