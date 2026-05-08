package com.karaokeflow.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.karaokeflow.core.database.entity.AudioStemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AudioStemDao {

    @Query("SELECT * FROM audio_stems WHERE songId = :songId")
    fun observeBySongId(songId: String): Flow<List<AudioStemEntity>>

    @Query("SELECT * FROM audio_stems WHERE songId = :songId")
    suspend fun getBySongId(songId: String): List<AudioStemEntity>

    @Query("SELECT * FROM audio_stems WHERE songId = :songId AND stemType = :stemType LIMIT 1")
    suspend fun getBySongIdAndType(songId: String, stemType: String): AudioStemEntity?

    @Upsert
    suspend fun upsert(stem: AudioStemEntity)

    @Upsert
    suspend fun upsertAll(stems: List<AudioStemEntity>)

    @Query("DELETE FROM audio_stems WHERE songId = :songId")
    suspend fun deleteBySongId(songId: String)
}
