package com.karaokeflow.core.domain.usecase

import com.karaokeflow.core.domain.model.ProcessingJob
import com.karaokeflow.core.domain.repository.ProcessingRepository
import kotlinx.coroutines.flow.Flow

class GetProcessingStatusUseCase(
    private val processingRepository: ProcessingRepository,
) {
    operator fun invoke(songId: String): Flow<ProcessingJob?> =
        processingRepository.observeJobBySongId(songId)
}
