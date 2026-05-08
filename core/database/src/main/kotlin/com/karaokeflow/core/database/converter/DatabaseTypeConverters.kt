package com.karaokeflow.core.database.converter

import androidx.room.TypeConverter

class DatabaseTypeConverters {

    @TypeConverter
    fun fromByteArray(value: ByteArray?): String? =
        value?.let { android.util.Base64.encodeToString(it, android.util.Base64.NO_WRAP) }

    @TypeConverter
    fun toByteArray(value: String?): ByteArray? =
        value?.let { android.util.Base64.decode(it, android.util.Base64.NO_WRAP) }
}
