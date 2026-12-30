package com.wildlife.feasibility

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** What a photo file says about when and where it was taken. iNaturalist reads the same data. */
data class PhotoDetails(val takenAt: LocalDateTime?, val latitude: Double? = null, val longitude: Double? = null) {
    companion object {
        private val exifFormat = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss")

        /**
         * Returns null when the photo cannot be opened. Android removes the location without the
         * permission for the location of media.
         */
        fun read(context: Context, photo: Uri): PhotoDetails? {
            val details = read(context.contentResolver, photo) ?: return null
            if (details.latitude != null || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return details
            // Android does not promise that a chosen document keeps the location, only that the original has it.
            val original = runCatching {
                MediaStore.getMediaUri(context, photo)?.let { read(context.contentResolver, MediaStore.setRequireOriginal(it)) }
            }.getOrNull()
            return original?.takeIf { it.latitude != null } ?: details
        }

        private fun read(resolver: ContentResolver, photo: Uri): PhotoDetails? = runCatching {
            resolver.openInputStream(photo)?.use { file ->
                val exif = runCatching { ExifInterface(file) }.getOrNull()
                // What Android removes can be left as zeros.
                val place = exif?.latLong?.takeUnless { (latitude, longitude) -> latitude == 0.0 && longitude == 0.0 }
                PhotoDetails(
                    takenAt = exif?.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                        ?.let { runCatching { LocalDateTime.parse(it, exifFormat) }.getOrNull() },
                    latitude = place?.get(0),
                    longitude = place?.get(1),
                )
            }
        }.getOrNull()
    }
}
