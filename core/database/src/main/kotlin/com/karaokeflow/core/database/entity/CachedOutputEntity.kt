package com.karaokeflow.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cached_outputs",
    foreignKeys = [
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["songId"],
            childColumns = ["songId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index(value = ["songId", "outputType"], unique = true),
    ]
)
data class CachedOutputEntity(
    @PrimaryKey val cacheId: String,
    val songId: String,
    val outputType: String,
    val filePath: String?,
    val dataBlob: ByteArray?,
    val checksum: String,
    val sizeBytes: Long,
    val modelPipelineVersion: String,
    val createdAtMs: Long,
    val lastAccessedAtMs: Long,
    val isValid: Boolean = true,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CachedOutputEntity) return false
        return cacheId == other.cacheId
    }

    override fun hashCode(): Int = cacheId.hashCode()
}

enum class CacheOutputType {
    LRC_FILE,
    STEM_VOCAL,
    STEM_INSTRUMENTAL,
    WAVEFORM_DATA,
    DECODED_WAV_STEREO,
    DECODED_WAV_WHISPER,
}
