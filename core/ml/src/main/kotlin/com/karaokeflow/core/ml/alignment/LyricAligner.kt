package com.karaokeflow.core.ml.alignment

import com.karaokeflow.core.domain.model.AlignedLyrics
import com.karaokeflow.core.domain.model.TranscriptionSegment
import java.io.File

/**
 * Aligns raw transcription segments into LRC-format lyric timing.
 *
 * This is a pure CPU computation layer — no TFLite inference, no I/O outside the optional
 * DTW audio refinement pass. May run on Dispatchers.Default.
 *
 * Invariants enforced by implementations:
 * - Output lyric lines never overlap in time.
 * - Minimum segment duration is enforced (short segments merged).
 * - Word timings within a line are monotonically increasing.
 */
interface LyricAligner {

    /**
     * Align [segments] into LRC output.
     *
     * @param segments Word-level segments from [Transcriber]
     * @param vocalFile Optional vocal stem for DTW-based timing refinement
     * @param refineWithAudio When true and [vocalFile] is non-null, runs a DTW pass to
     *   tighten word boundaries using the audio signal. Adds ~1–5s of processing time.
     * @return [AlignedLyrics] with line-level and word-level LRC entries
     */
    suspend fun align(
        segments: List<TranscriptionSegment>,
        vocalFile: File? = null,
        refineWithAudio: Boolean = false,
    ): AlignedLyrics

    /**
     * Serialize [lyrics] to LRC file format.
     *
     * @param wordLevel When true, emits enhanced LRC with word-level `<mm:ss.cs>` tags.
     *   Standard LRC players ignore the word-level tags gracefully.
     */
    fun toLrcString(lyrics: AlignedLyrics, wordLevel: Boolean = true): String
}
