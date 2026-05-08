package com.karaokeflow.core.domain.usecase

import com.karaokeflow.core.domain.model.Lyric
import com.karaokeflow.core.domain.model.Song
import com.karaokeflow.core.domain.repository.LyricRepository
import com.karaokeflow.core.domain.repository.SongRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class GetSongWithLyricsUseCase(
    private val songRepository: SongRepository,
    private val lyricRepository: LyricRepository,
) {
    operator fun invoke(songId: String): Flow<Pair<Song?, List<Lyric>>> =
        songRepository.observeById(songId)
            .combine(lyricRepository.observeBySongId(songId)) { song, lyrics ->
                song to lyrics
            }
}
