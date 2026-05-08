package com.karaokeflow.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.karaokeflow.core.database.entity.CachedOutputEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CachedOutputDao {

    @Query("SELECT * FROM cached_outputs WHERE songId = :songId")
    fun observeBySongId(songId: String): Flow<List<CachedOutputEntity>>

    @Query("SELECT * FROM cached_outputs WHERE songId = :songId")
    suspend fun getBySongId(songId: String): List<CachedOutputEntity>

    @Query("SELECT * FROM cached_outputs WHERE songId = :songId AND outputType = :outputType AND isValid = 1 LIMIT 1")
    suspend fun getByType(songId: String, outputType: String): CachedOutputEntity?

    @Upsert
    suspend fun upsert(output: CachedOutputEntity)

    @Query("UPDATE cached_outputs SET lastAccessedAtMs = :now WHERE cacheId = :cacheId")
    suspend fun updateLastAccessed(cacheId: String, now: Long)

    @Query("UPDATE cached_outputs SET isValid = 0 WHERE songId = :songId")
    suspend fun invalidateAll(songId: String)

    @Query("DELETE FROM cached_outputs WHERE songId = :songId")
    suspend fun deleteBySongId(songId: String)
}
