package com.karaokeflow.core.data.di

import com.karaokeflow.core.data.repository.LyricRepositoryImpl
import com.karaokeflow.core.data.repository.ProcessingRepositoryImpl
import com.karaokeflow.core.data.repository.SongRepositoryImpl
import com.karaokeflow.core.domain.repository.LyricRepository
import com.karaokeflow.core.domain.repository.ProcessingRepository
import com.karaokeflow.core.domain.repository.SongRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    @Singleton
    abstract fun bindsSongRepository(impl: SongRepositoryImpl): SongRepository

    @Binds
    @Singleton
    abstract fun bindsProcessingRepository(impl: ProcessingRepositoryImpl): ProcessingRepository

    @Binds
    @Singleton
    abstract fun bindsLyricRepository(impl: LyricRepositoryImpl): LyricRepository
}
