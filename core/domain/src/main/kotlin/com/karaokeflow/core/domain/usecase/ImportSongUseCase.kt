package com.karaokeflow.core.domain.usecase

import com.karaokeflow.core.domain.model.Song
import com.karaokeflow.core.domain.repository.SongRepository
import java.io.File

class ImportSongUseCase(
    private val songRepository: SongRepository,
) {
    suspend operator fun invoke(sourceFile: File): Result<Song> = runCatching {
        require(sourceFile.exists()) { "Source file does not exist: ${sourceFile.path}" }
        require(sourceFile.length() > 0) { "Source file is empty: ${sourceFile.path}" }

        val existingByHash = songRepository.getByFileHash(sourceFile.sha256())
        if (existingByHash != null) return Result.success(existingByHash)

        songRepository.importFromFile(sourceFile)
    }

    private fun File.sha256(): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        inputStream().use { stream ->
            val buffer = ByteArray(8192)
            var bytesRead: Int
            while (stream.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
