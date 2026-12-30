package com.wildlife.feasibility

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.wildlife.feasibility.data.WildlifeRepository
import com.wildlife.feasibility.ui.album.GeoPoint
import com.wildlife.feasibility.ui.screens.map.mapArea
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Keeps the detailed map around every place of the user, and around the phone if it says where it
 * is, for when there is no internet. It asks for areas of about 10 km, never for exact places, and
 * not for the ones that the user hides.
 */
class MapSaver(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val tiles = MapTiles.get(applicationContext)
        val repository = WildlifeRepository.get(applicationContext)
        val hidden = repository.hiddenFromMap.first()
        val here = PhoneLocation.last(applicationContext)?.let { mapArea(it.latitude, it.longitude) }
        val areas = listOfNotNull(here) + repository.snapshot.first().observations.mapNotNull { it.mapArea(hidden) }
        var failed = false
        for (some in missing(areas.distinct(), tiles::isSaved).take(MOST_AT_ONCE).chunked(TOGETHER)) {
            val saved = some.map { async { runCatching { tiles.save(it) }.onFailure { e -> if (e !is IOException) throw e }.isSuccess } }.awaitAll()
            // Without internet. One that fails does not stop the others.
            if (saved.none { it }) return@withContext Result.retry()
            failed = failed || false in saved
        }
        if (failed) Result.retry() else Result.success()
    }

    companion object {
        private const val NAME = "wildlife-map-saver"
        /** OpenFreeMap allows 3,000 squares in one download. The rest wait for the next time that the app opens. */
        private const val MOST_AT_ONCE = 1_500
        /** It allows four at the same time. */
        private const val TOGETHER = 4

        /** Does nothing when everything is saved. Only without spending mobile data. */
        fun schedule(context: Context) {
            val request = OneTimeWorkRequestBuilder<MapSaver>()
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).setRequiresStorageNotLow(true).build(),
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(NAME, ExistingWorkPolicy.KEEP, request)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(NAME)
        }

        /** What is still to save, place by place. */
        internal fun missing(areas: List<GeoPoint>, isSaved: (MapTile) -> Boolean): List<MapTile> =
            areas.flatMap { MapTiles.around(it.longitude.toDouble(), it.latitude.toDouble()) }.distinct().filterNot(isSaved)
    }
}
