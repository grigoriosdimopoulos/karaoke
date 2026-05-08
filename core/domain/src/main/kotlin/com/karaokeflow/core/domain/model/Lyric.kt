package com.karaokeflow.core.domain.model

data class Lyric(
    val lyricId: String,
    val songId: String,
    val lineIndex: Int,
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val words: List<WordTiming>,
    val confidenceScore: Float,
    val isEdited: Boolean,
    val editedAtMs: Long?,
    val transcriptionModelVersion: String,
    val alignmentModelVersion: String,
)

data class WordTiming(
    val word: String,
    val startMs: Long,
    val endMs: Long,
    val confidence: Float,
)
