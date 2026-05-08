package com.karaokeflow.core.network.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Network DI module. Retrofit and OkHttp bindings are wired here in Phase 5
 * when model weight download via :core:network is implemented.
 *
 * Reserved for future use — do not add placeholder implementations.
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule
