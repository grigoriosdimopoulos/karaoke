package com.karaokeflow.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.karaokeflow.core.database.converter.DatabaseTypeConverters
import com.karaokeflow.core.database.dao.AudioStemDao
import com.karaokeflow.core.database.dao.CachedOutputDao
import com.karaokeflow.core.database.dao.LyricDao
import com.karaokeflow.core.database.dao.ProcessingJobDao
import com.karaokeflow.core.database.dao.SongDao
import com.karaokeflow.core.database.entity.AudioStemEntity
import com.karaokeflow.core.database.entity.CachedOutputEntity
import com.karaokeflow.core.database.entity.LyricEntity
import com.karaokeflow.core.database.entity.ProcessingJobEntity
import com.karaokeflow.core.database.entity.SongEntity

@Database(
    entities = [
        SongEntity::class,
        ProcessingJobEntity::class,
        AudioStemEntity::class,
        LyricEntity::class,
        CachedOutputEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(DatabaseTypeConverters::class)
abstract class KaraokeDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao
    abstract fun processingJobDao(): ProcessingJobDao
    abstract fun audioStemDao(): AudioStemDao
    abstract fun lyricDao(): LyricDao
    abstract fun cachedOutputDao(): CachedOutputDao

    companion object {
        const val DATABASE_NAME = "karaoke_flow.db"
    }
}
