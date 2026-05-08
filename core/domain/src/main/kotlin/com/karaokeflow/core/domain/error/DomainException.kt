package com.karaokeflow.core.domain.error

sealed class DomainException(message: String, cause: Throwable? = null) : Exception(message, cause) {

    class SongNotFound(songId: String) :
        DomainException("Song not found: $songId")

    class AlreadyProcessed(songId: String) :
        DomainException("Song already processed: $songId")

    class ProcessingAlreadyInProgress(songId: String) :
        DomainException("Processing already in progress for song: $songId")

    class UnsupportedAudioFormat(mimeType: String) :
        DomainException("Unsupported audio format: $mimeType")

    class ModelValidation(assetPath: String, expectedChecksum: String, actualChecksum: String) :
        DomainException("Model integrity check failed for $assetPath. Expected: $expectedChecksum, Got: $actualChecksum")

    class InsufficientStorage(requiredBytes: Long, availableBytes: Long) :
        DomainException("Insufficient storage. Required: $requiredBytes bytes, Available: $availableBytes bytes")
}
