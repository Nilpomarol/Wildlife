package com.wildlife.feasibility

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri

/** The official iNaturalist app, where observations are created. Wildlife never uploads itself. */
object INaturalistApp {
    const val WEB_URL = "https://www.inaturalist.org"
    const val WEB_SIGNUP_URL = "$WEB_URL/signup"
    const val WEB_UPLOAD_URL = "$WEB_URL/observations/upload"
    const val STORE_URL = "https://play.google.com/store/apps/details?id=org.inaturalist.android"

    /** Both official apps accept shared photos. The manifest must list them under `queries`. */
    private val packages = listOf("org.inaturalist.android", "org.inaturalist.iNaturalistMobile")

    /** Opens the app, or returns null when it is not installed. */
    fun launchIntent(context: Context): Intent? =
        packages.firstNotNullOfOrNull(context.packageManager::getLaunchIntentForPackage)

    /**
     * Shares the original files, so that iNaturalist reads their date and location itself.
     * Returns null when the app is not installed.
     */
    fun shareIntent(context: Context, photos: List<Uri>): Intent? {
        val target = launchIntent(context)?.`package` ?: return null
        val intent = if (photos.size == 1) {
            Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, photos.single())
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE)
                .putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(photos))
        }
        return intent.apply {
            type = "image/*"
            setPackage(target)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            // The read permission covers only what is in clipData.
            clipData = ClipData.newRawUri("Wildlife photos", photos.first()).apply {
                photos.drop(1).forEach { addItem(ClipData.Item(it)) }
            }
        }
    }
}

/** Remembers that photos were shared, so the app can look for the new observation. */
class ShareStore(context: Context) {
    private val resolver = context.applicationContext.contentResolver
    private val preferences = context.getSharedPreferences("wildlife_share", Context.MODE_PRIVATE)

    /** The first of the shared photos. Only its address is kept, with permission to read it. */
    val photo: Uri? get() = preferences.getString(KEY_PHOTO, null)?.let(Uri::parse)

    fun save(photo: Uri? = null, nowMs: Long = System.currentTimeMillis()) {
        val before = this.photo
        val kept = photo?.takeIf(::keepReading)
        if (before != null && before != kept) stopReading(before)
        preferences.edit().putLong(KEY_SHARED_AT, nowMs).putString(KEY_PHOTO, kept?.toString()).apply()
    }

    fun clear() {
        photo?.let(::stopReading)
        preferences.edit().clear().apply()
    }

    /** Without this, the permission ends when the page for sharing closes. */
    private fun keepReading(photo: Uri): Boolean = try {
        resolver.takePersistableUriPermission(photo, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        true
    } catch (_: SecurityException) {
        false
    }

    private fun stopReading(photo: Uri) = try {
        resolver.releasePersistableUriPermission(photo, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    } catch (_: SecurityException) {
        // The photo or its permission is already gone.
    }

    fun changes() = preferences.changes()

    /** Whether photos were shared in the last [periodMs] and no observation has appeared since. */
    fun isWaiting(periodMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean =
        nowMs - preferences.getLong(KEY_SHARED_AT, 0L) in 0 until periodMs

    companion object {
        /** While the app is open, how long to keep checking for the new observation. */
        const val WATCH_MS = 10L * 60 * 1_000
        /** How long Home mentions it. The user may have cancelled in iNaturalist. */
        const val REMINDER_MS = 24L * 60 * 60 * 1_000
        private const val KEY_SHARED_AT = "shared_at"
        private const val KEY_PHOTO = "photo"
    }
}
