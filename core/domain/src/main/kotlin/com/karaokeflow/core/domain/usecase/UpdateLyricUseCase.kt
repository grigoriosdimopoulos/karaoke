package com.karaokeflow.core.domain.usecase

import com.karaokeflow.core.domain.model.Lyric
import com.karaokeflow.core.domain.repository.LyricRepository

class UpdateLyricUseCase(
    private val lyricRepository: LyricRepository,
) {
    suspend operator fun invoke(lyric: Lyric, newText: String): Result<Unit> = runCatching {
        require(newText.isNotBlank()) { "Lyric text must not be blank" }
        lyricRepository.updateLyric(
            lyric.copy(
                text = newText.trim(),
                isEdited = true,
                editedAtMs = System.currentTimeMillis(),
            )
        )
    }
}
