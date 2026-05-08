package com.karaokeflow.core.ml.di

import android.content.Context
import com.karaokeflow.core.ml.util.TFLiteModelValidator
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import java.util.concurrent.Executors
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object MlModule {

    /**
     * Single-threaded ML inference dispatcher.
     * TFLite Interpreter is not thread-safe — this dispatcher prevents concurrent inference.
     * Named "ml-inference" for profiler/symbolication clarity.
     */
    @Provides
    @Singleton
    @Named("MlInference")
    fun providesMlInferenceDispatcher(): CoroutineDispatcher =
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "ml-inference").apply { isDaemon = true }
        }.asCoroutineDispatcher()

    @Provides
    @Singleton
    fun providesTFLiteModelValidator(
        @ApplicationContext context: Context,
    ): TFLiteModelValidator = TFLiteModelValidator(context)
}
