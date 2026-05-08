package com.karaokeflow.core.common.util

object TimeUtils {

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = durationMs / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return "%02d:%02d".format(minutes, seconds)
    }

    fun formatLrcTimestamp(positionMs: Long): String {
        val minutes = positionMs / 60_000
        val seconds = (positionMs % 60_000) / 1000
        val centiseconds = (positionMs % 1000) / 10
        return "[%02d:%02d.%02d]".format(minutes, seconds, centiseconds)
    }

    fun parseLrcTimestampMs(timestamp: String): Long {
        val cleaned = timestamp.trim('[', ']')
        val parts = cleaned.split(":", ".")
        if (parts.size < 2) return 0L
        val minutes = parts[0].toLongOrNull() ?: return 0L
        val seconds = parts[1].toLongOrNull() ?: return 0L
        val centiseconds = parts.getOrNull(2)?.toLongOrNull() ?: 0L
        return minutes * 60_000 + seconds * 1_000 + centiseconds * 10
    }

    fun nowMs(): Long = System.currentTimeMillis()
}
