package com.karaokeflow.core.ml.util

import android.content.Context
import com.karaokeflow.core.domain.error.DomainException
import java.security.MessageDigest

/**
 * Validates TFLite model assets by SHA-256 checksum before first use.
 * Prevents inference on corrupted or tampered model files.
 */
class TFLiteModelValidator(private val context: Context) {

    private val validatedModels = mutableSetOf<String>()

    /**
     * Validate [assetPath] against [expectedSha256].
     * No-op on subsequent calls for the same path (cached per process lifetime).
     *
     * @throws DomainException.ModelValidation if checksum does not match
     */
    fun validate(assetPath: String, expectedSha256: String) {
        if (assetPath in validatedModels) return

        val actualChecksum = computeChecksum(assetPath)
        if (!actualChecksum.equals(expectedSha256, ignoreCase = true)) {
            throw DomainException.ModelValidation(assetPath, expectedSha256, actualChecksum)
        }
        validatedModels += assetPath
    }

    private fun computeChecksum(assetPath: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        context.assets.open(assetPath).use { stream ->
            val buffer = ByteArray(8192)
            var bytesRead: Int
            while (stream.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
