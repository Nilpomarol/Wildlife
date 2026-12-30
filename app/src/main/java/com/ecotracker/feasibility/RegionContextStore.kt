package com.wildlife.feasibility

import android.content.Context

enum class CurrentRegionSource { CURRENT_FIX, LAST_KNOWN_FIX, UNAVAILABLE }

/** Why an album is open, so that the screen can say it when the user did not choose it. */
enum class OpenAlbumReason {
    CHOSEN,
    HERE,
    /** There is no location now: the region where the phone was last. */
    LAST_REGION,
    /** There is no location: the album that was open last. */
    LAST_ALBUM,
    /** The phone is in a region that has no album. */
    NO_ALBUM_HERE,
    /** There has never been a location: the region of the latest sighting. */
    LAST_SIGHTING,
}

data class OpenAlbum(val regionKey: String, val reason: OpenAlbumReason)

data class CurrentRegionContext(
    val regionKey: String?,
    val source: CurrentRegionSource,
    val locatedAtMs: Long?,
)

/**
 * Keeps physical location context separate from the guide being browsed.
 *
 * The current region can only be written from a boundary-assigned device location. Collection may
 * have another album open, but that choice never changes regional progress.
 */
class RegionContextStore(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    fun currentRegion(): CurrentRegionContext {
        val source = preferences.getString(KEY_CURRENT_SOURCE, null)
            ?.let { runCatching { CurrentRegionSource.valueOf(it) }.getOrNull() }
            ?: CurrentRegionSource.UNAVAILABLE
        return CurrentRegionContext(
            regionKey = preferences.getString(KEY_CURRENT_REGION, null)
                .takeIf { source != CurrentRegionSource.UNAVAILABLE },
            source = source,
            locatedAtMs = preferences.getLong(KEY_LOCATED_AT, -1L).takeIf { it >= 0L },
        )
    }

    fun currentRegionKey(installedRegionKeys: Set<String>): String? =
        currentRegion().regionKey?.takeIf { it in installedRegionKeys }

    /** Where the phone is, only while it gives its location. */
    fun here(installedRegionKeys: Set<String>): String? =
        currentRegionKey(installedRegionKeys).takeUnless { preferences.getBoolean(KEY_LOCATION_MISSING, true) }

    /** The album to show, or null when only the user can say it. It never picks one silently. */
    fun openAlbum(installedRegionKeys: Set<String>, latestSighting: String? = null): OpenAlbum? {
        fun saved(key: String) = preferences.getString(key, null)?.takeIf { it in installedRegionKeys }
        val located = !preferences.getBoolean(KEY_LOCATION_MISSING, true)
        saved(KEY_BROWSED_REGION)?.let { return OpenAlbum(it, OpenAlbumReason.CHOSEN) }
        currentRegionKey(installedRegionKeys)?.let {
            return OpenAlbum(it, if (located) OpenAlbumReason.HERE else OpenAlbumReason.LAST_REGION)
        }
        saved(KEY_LAST_ALBUM)?.let {
            return OpenAlbum(it, if (located) OpenAlbumReason.NO_ALBUM_HERE else OpenAlbumReason.LAST_ALBUM)
        }
        return latestSighting?.takeIf { it in installedRegionKeys }
            ?.let { OpenAlbum(it, if (located) OpenAlbumReason.NO_ALBUM_HERE else OpenAlbumReason.LAST_SIGHTING) }
    }

    /** Opens another album until the app starts again. */
    fun selectAlbum(regionKey: String) {
        require(regionKey.isNotBlank()) { "A regional catalogue key is required." }
        preferences.edit()
            .putString(KEY_BROWSED_REGION, regionKey)
            .putString(KEY_LAST_ALBUM, regionKey)
            .apply()
    }

    /** Collection goes back to the region where the phone is. */
    fun followCurrentRegion() {
        preferences.edit().remove(KEY_BROWSED_REGION).apply()
    }

    /** The phone gives no location now. */
    fun markCurrentAsLastKnown(): Boolean {
        preferences.edit().putBoolean(KEY_LOCATION_MISSING, true).apply()
        val current = currentRegion()
        if (current.regionKey == null || current.source != CurrentRegionSource.CURRENT_FIX) return false
        preferences.edit()
            .putString(KEY_CURRENT_SOURCE, CurrentRegionSource.LAST_KNOWN_FIX.name)
            .apply()
        return true
    }

    /** Records only a unique, supported land-boundary match; every other result is unavailable. */
    fun recordLocation(
        latitude: Double,
        longitude: Double,
        locatedAtMs: Long,
        isCurrentFix: Boolean,
        installedRegionKeys: Set<String>,
    ): CurrentRegionContext {
        val regionKey = RegionalBoundaryAssetLoader.load(appContext)
            .regionAt(latitude, longitude)
            ?.takeIf { it in installedRegionKeys }
        val source = when {
            regionKey == null -> CurrentRegionSource.UNAVAILABLE
            isCurrentFix -> CurrentRegionSource.CURRENT_FIX
            else -> CurrentRegionSource.LAST_KNOWN_FIX
        }
        preferences.edit()
            .putString(KEY_CURRENT_SOURCE, source.name)
            .putLong(KEY_LOCATED_AT, locatedAtMs)
            .putBoolean(KEY_LOCATION_MISSING, false)
            .apply {
                if (regionKey == null) remove(KEY_CURRENT_REGION)
                else putString(KEY_CURRENT_REGION, regionKey)
            }
            .apply()
        return CurrentRegionContext(regionKey, source, locatedAtMs)
    }

    /** The region whose colours the app had last, for its next start and for its other windows. */
    var appRegion: String?
        get() = preferences.getString(KEY_APP_REGION, null)
        set(value) = preferences.edit().putString(KEY_APP_REGION, value).apply()

    fun changes() = preferences.changes()

    fun clear() = preferences.edit().clear().commit()

    companion object {
        private const val PREFERENCES = "region_context"
        private const val KEY_CURRENT_REGION = "current_region_key"
        private const val KEY_CURRENT_SOURCE = "current_region_source"
        private const val KEY_LOCATED_AT = "current_region_located_at_ms"
        private const val KEY_BROWSED_REGION = "browsed_region_key"
        private const val KEY_LAST_ALBUM = "last_album_region_key"
        private const val KEY_APP_REGION = "app_region_key"
        private const val KEY_LOCATION_MISSING = "location_missing"
    }
}

/**
 * The region that gives its colours to the app: where the phone is, or else the one of the latest
 * sighting. While the sightings are still [loading], the one it had [last].
 */
internal fun appRegion(here: String?, loading: Boolean, latestSighting: String?, last: String?): String? =
    here ?: if (loading) last else latestSighting
