package com.wildlife.feasibility

object ObservationLifecyclePolicy {
    const val STALE_AFTER_MS = 24L * 60L * 60L * 1_000L

    fun isStale(lastSyncedAtMs: Long?, nowMs: Long): Boolean =
        lastSyncedAtMs == null || nowMs - lastSyncedAtMs > STALE_AFTER_MS

    fun qualityTransition(
        previousQualityGrade: String?,
        observation: SyncedObservation,
        detectedAtMs: Long,
    ): ObservationQualityTransition? {
        if (previousQualityGrade == null || previousQualityGrade == observation.qualityGrade) {
            return null
        }
        return ObservationQualityTransition(
            observationUuid = observation.uuid,
            label = observation.label,
            fromQualityGrade = previousQualityGrade,
            toQualityGrade = observation.qualityGrade,
            detectedAtMs = detectedAtMs,
        )
    }
}
