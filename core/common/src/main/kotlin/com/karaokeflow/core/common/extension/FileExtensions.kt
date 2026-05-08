package com.karaokeflow.core.common.extension

import java.io.File
import java.security.MessageDigest

fun File.sha256(): String {
    val digest = MessageDigest.getInstance("SHA-256")
    inputStream().use { stream ->
        val buffer = ByteArray(8192)
        var bytesRead: Int
        while (stream.read(buffer).also { bytesRead = it } != -1) {
            digest.update(buffer, 0, bytesRead)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

fun File.deleteQuietly(): Boolean = runCatching { delete() }.getOrDefault(false)

fun File.formatSize(): String {
    val kb = length() / 1024.0
    val mb = kb / 1024.0
    return when {
        mb >= 1.0 -> "%.1f MB".format(mb)
        kb >= 1.0 -> "%.1f KB".format(kb)
        else -> "${length()} B"
    }
}

fun File.ensureParentDirsExist(): File {
    parentFile?.mkdirs()
    return this
}
