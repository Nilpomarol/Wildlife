package com.wildlife.feasibility

import android.content.Context
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.WildlifeRepository
import java.io.File
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LocalDataInventory(
    val appVersionName: String = "unknown",
    val appVersionCode: Long = 0,
    val androidSdk: Int = 0,
    val accountLinked: Boolean = false,
    val cachedObservations: Int = 0,
    val hiddenMapObservations: Int = 0,
    val catalogueSpecies: Int = 0,
    val imageCacheBytes: Long = 0,
    val imageCacheCapacityBytes: Long = 0,
    val lastObservationSyncAtMs: Long? = null,
) {
    fun privacySafeTestReport(observationSyncErrorPresent: Boolean): String = buildString {
        appendLine("Wildlife test report")
        appendLine("App: $appVersionName ($appVersionCode)")
        appendLine("Android SDK: $androidSdk")
        appendLine("Account linked: ${yesNo(accountLinked)}")
        appendLine("Last observation sync: ${lastObservationSyncAtMs?.let(Instant::ofEpochMilli) ?: "never"}")
        appendLine("Observation sync error present: ${yesNo(observationSyncErrorPresent)}")
        appendLine("Cached observations: $cachedObservations")
        appendLine("Map-hidden observations: $hiddenMapObservations")
        appendLine("Catalogue species: $catalogueSpecies")
        append("Stored images: ${formatBytes(imageCacheBytes)} of ${formatBytes(imageCacheCapacityBytes)}")
    }

    private fun yesNo(value: Boolean) = if (value) "yes" else "no"
}

@OptIn(ExperimentalCoilApi::class)
class LocalDataManager(context: Context) {
    private val appContext = context.applicationContext

    fun inventory(
        snapshot: Snapshot,
        hiddenFromMap: Int,
        catalogueSpecies: Int,
    ): LocalDataInventory {
        val packageInfo = appContext.packageManager.getPackageInfo(appContext.packageName, 0)
        val images = appContext.imageLoader.diskCache
        return LocalDataInventory(
            appVersionName = packageInfo.versionName ?: "unknown",
            appVersionCode = PackageInfoCompat.getLongVersionCode(packageInfo),
            androidSdk = Build.VERSION.SDK_INT,
            accountLinked = snapshot.account != null,
            cachedObservations = snapshot.observations.size,
            hiddenMapObservations = hiddenFromMap,
            catalogueSpecies = catalogueSpecies,
            imageCacheBytes = images?.size ?: 0,
            imageCacheCapacityBytes = images?.maxSize ?: 0,
            lastObservationSyncAtMs = snapshot.account?.lastSyncedAtMs,
        )
    }

    /** Deletes everything about the user. The species guides inside the app stay. */
    suspend fun clearAllLocalData() = withContext(Dispatchers.IO) {
        ObservationSyncScheduler.cancel(appContext)
        WildlifeRepository.get(appContext).deleteEverything()
        ShareStore(appContext).clear()
        val cleared = listOf(
            ProgressionStore(appContext).clear(),
            NearbyDiscoveryStore(appContext).clear(),
            RegionContextStore(appContext).clear(),
        )
        ObservationDensityStore(appContext).clear()
        appContext.imageLoader.memoryCache?.clear()
        appContext.imageLoader.diskCache?.clear()
        check(cleared.all { it } && deleteOlderVersionsData()) { "Some data could not be deleted." }
    }

    /** What earlier versions of the app may have left behind. Returns whether it is all gone. */
    private fun deleteOlderVersionsData(): Boolean {
        val databases = OLDER_DATABASES.all {
            !appContext.getDatabasePath(it).exists() || appContext.deleteDatabase(it)
        }
        val preferences = OLDER_PREFERENCES.map(appContext::deleteSharedPreferences).all { it }
        val folders = OLDER_FOLDERS.all { File(appContext.filesDir, it).deleteRecursively() }
        return databases && preferences && folders
    }

    private companion object {
        val OLDER_DATABASES = listOf(
            "wildlife_observation_cache.db",
            "wildlife_observations.db",
            "wildlife_catalogue.db",
            "remote-taxon-cache.db",
            "reference-media-index.db",
            "reference-media-rejections.db",
            "media-prefetch.db",
        )
        val OLDER_PREFERENCES = listOf("linked_inaturalist_account", "handoff_markers")
        val OLDER_FOLDERS = listOf("handoffs", "reference_media_v2", "exports", "auto-backups")
    }
}

internal fun formatBytes(bytes: Long): String = when {
    bytes < 1_024 -> "$bytes B"
    bytes < 1_024 * 1_024 -> "${bytes / 1_024} KiB"
    else -> "${bytes / (1_024 * 1_024)} MiB"
}
