package com.wildlife.feasibility

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.wildlife.feasibility.data.WildlifeRepository
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/**
 * Performs one conservative, read-only observation refresh. WorkManager persists the schedule
 * across process death and applies its own exponential retry delay when the public APIs fail.
 */
class ObservationSyncWorker(
    appContext: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(appContext, parameters) {
    override suspend fun doWork(): Result = try {
        ObservationSync.run(applicationContext)
        Result.success()
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        Result.retry()
    }
}

/** Owns one low-frequency schedule for all public observations belonging to the linked account. */
object ObservationSyncScheduler {
    private const val UNIQUE_WORK_NAME = "wildlife-public-observation-sync"
    private const val INTERVAL_HOURS = 12L
    private const val BACKOFF_MINUTES = 30L

    suspend fun schedule(context: Context) {
        if (WildlifeRepository.get(context).account.first() == null) {
            cancel(context)
            return
        }
        val request = PeriodicWorkRequestBuilder<ObservationSyncWorker>(INTERVAL_HOURS, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build(),
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_MINUTES, TimeUnit.MINUTES)
            .addTag(UNIQUE_WORK_NAME)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_WORK_NAME)
    }
}
