package com.karaokeflow.core.data.mapper

import com.karaokeflow.core.database.entity.LyricEntity
import com.karaokeflow.core.domain.model.Lyric
import com.karaokeflow.core.domain.model.WordTiming
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

class LyricMapper @Inject constructor() {

    fun toDomain(entity: LyricEntity): Lyric = Lyric(
        lyricId = entity.lyricId,
        songId = entity.songId,
        lineIndex = entity.lineIndex,
        text = entity.text,
        startMs = entity.startMs,
        endMs = entity.endMs,
        words = runCatching { Json.decodeFromString<List<WordTiming>>(entity.wordTimingsJson) }
            .getOrDefault(emptyList()),
        confidenceScore = entity.confidenceScore,
        isEdited = entity.isEdited,
        editedAtMs = entity.editedAtMs,
        transcriptionModelVersion = entity.transcriptionModelVersion,
        alignmentModelVersion = entity.alignmentModelVersion,
    )

    fun toEntity(domain: Lyric): LyricEntity = LyricEntity(
        lyricId = domain.lyricId,
        songId = domain.songId,
        lineIndex = domain.lineIndex,
        text = domain.text,
        startMs = domain.startMs,
        endMs = domain.endMs,
        wordTimingsJson = Json.encodeToString(domain.words),
        confidenceScore = domain.confidenceScore,
        isEdited = domain.isEdited,
        editedAtMs = domain.editedAtMs,
        transcriptionModelVersion = domain.transcriptionModelVersion,
        alignmentModelVersion = domain.alignmentModelVersion,
    )
}
