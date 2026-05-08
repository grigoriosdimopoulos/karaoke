package com.karaokeflow.core.domain.usecase

import com.karaokeflow.core.domain.error.DomainException
import com.karaokeflow.core.domain.model.ProcessingStatus
import com.karaokeflow.core.domain.repository.ProcessingRepository
import com.karaokeflow.core.domain.repository.SongRepository

class StartProcessingUseCase(
    private val songRepository: SongRepository,
    private val processingRepository: ProcessingRepository,
) {
    suspend operator fun invoke(songId: String): Result<String> = runCatching {
        val song = songRepository.getById(songId)
            ?: throw DomainException.SongNotFound(songId)

        if (song.processingStatus == ProcessingStatus.COMPLETED) {
            throw DomainException.AlreadyProcessed(songId)
        }

        if (song.processingStatus == ProcessingStatus.PROCESSING) {
            throw DomainException.ProcessingAlreadyInProgress(songId)
        }

        processingRepository.enqueueProcessingChain(songId)
    }
}
