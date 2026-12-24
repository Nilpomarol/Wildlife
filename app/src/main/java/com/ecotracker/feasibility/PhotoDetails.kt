package com.wildlife.feasibility

import android.content.ContentResolver
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** What a photo file says about when and where it was taken. iNaturalist reads the same data. */
data class PhotoDetails(val takenAt: LocalDateTime?, val hasLocation: Boolean) {
    companion object {
        private val exifFormat = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss")

        /** Returns null when the photo cannot be opened. */
        fun read(resolver: ContentResolver, photo: Uri): PhotoDetails? = runCatching {
            resolver.openInputStream(photo)?.use { file ->
                val exif = runCatching { ExifInterface(file) }.getOrNull()
                PhotoDetails(
                    takenAt = exif?.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                        ?.let { runCatching { LocalDateTime.parse(it, exifFormat) }.getOrNull() },
                    hasLocation = exif?.latLong != null,
                )
            }
        }.getOrNull()
    }
}
