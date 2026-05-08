package com.karaokeflow.core.database.di

import android.content.Context
import androidx.room.Room
import com.karaokeflow.core.database.KaraokeDatabase
import com.karaokeflow.core.database.dao.AudioStemDao
import com.karaokeflow.core.database.dao.CachedOutputDao
import com.karaokeflow.core.database.dao.LyricDao
import com.karaokeflow.core.database.dao.ProcessingJobDao
import com.karaokeflow.core.database.dao.SongDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun providesKaraokeDatabase(@ApplicationContext context: Context): KaraokeDatabase =
        Room.databaseBuilder(
            context,
            KaraokeDatabase::class.java,
            KaraokeDatabase.DATABASE_NAME,
        ).build()

    @Provides
    fun providesSongDao(database: KaraokeDatabase): SongDao = database.songDao()

    @Provides
    fun providesProcessingJobDao(database: KaraokeDatabase): ProcessingJobDao = database.processingJobDao()

    @Provides
    fun providesAudioStemDao(database: KaraokeDatabase): AudioStemDao = database.audioStemDao()

    @Provides
    fun providesLyricDao(database: KaraokeDatabase): LyricDao = database.lyricDao()

    @Provides
    fun providesCachedOutputDao(database: KaraokeDatabase): CachedOutputDao = database.cachedOutputDao()
}
