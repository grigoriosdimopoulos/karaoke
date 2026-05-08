package com.karaokeflow.core.common.extension

fun String.truncate(maxLength: Int, ellipsis: String = "…"): String =
    if (length <= maxLength) this else take(maxLength - ellipsis.length) + ellipsis

fun String.toSafeFileName(): String =
    replace(Regex("[^a-zA-Z0-9._-]"), "_").take(255)
