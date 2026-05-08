package com.karaokeflow.core.audio.di

import com.karaokeflow.core.audio.decode.AudioDecoder
import com.karaokeflow.core.audio.engine.AudioEngine
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Audio DI module.
 * [AudioDecoder] and [AudioEngine] bindings are declared here.
 * Implementations are provided once they are created in Phase 2.
 *
 * AudioEngine uses ActivityRetainedComponent scope — it must survive configuration changes
 * but not outlive the Activity stack. Binding is deferred to the feature module DI.
 */
@Module
@InstallIn(SingletonComponent::class)
object AudioModule
