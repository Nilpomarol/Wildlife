package com.wildlife.feasibility

data class ProgressionLevel(
    val key: String,
    val displayName: String,
    val thresholdXp: Int,
)

enum class XpEventType(val key: String) {
    CONFIRMED_OBSERVATION("confirmed_observation"),
    FIRST_SPECIES("first_species"),
    RESEARCH_GRADE("research_grade"),
    REGIONAL_DISCOVERY("regional_discovery"),
    REGIONAL_RARITY("regional_rarity"),
    REGIONAL_ICON_DISCOVERY("regional_icon_discovery"),
    REGIONAL_ESSENTIALS("regional_essentials"),
    REGIONAL_ICONS("regional_icons"),
    IDENTIFICATION_GIVEN("identification_given"),
    ANOMALY_CONFIRMED("anomaly_confirmed"),
    LEGACY("legacy"),
}

data class XpEventRecord(
    val eventKey: String,
    val type: XpEventType,
    val observationUuid: String?,
    val subjectTaxonId: Long?,
    val label: String?,
    val points: Int,
    val createdAtMs: Long,
)

data class ProgressionState(
    val rulesVersion: String,
    val totalXp: Int,
    val currentLevel: ProgressionLevel,
    val selectedTitle: ProgressionLevel,
    val nextLevel: ProgressionLevel?,
    val progressFraction: Float,
    val xpToNextLevel: Int?,
    val earnedLevels: List<ProgressionLevel>,
    val recentEvents: List<XpEventRecord>,
)

object ProgressionRules {
    val VERSION get() = GeneratedProgressionConfig.VERSION
    val levels get() = GeneratedProgressionConfig.levels
}

object ProgressionProjection {
    fun project(
        totalXp: Int,
        events: List<XpEventRecord> = emptyList(),
        recentLimit: Int = 5,
        selectedLevelKey: String? = null,
    ): ProgressionState {
        val safeXp = totalXp.coerceAtLeast(0)
        val currentIndex = ProgressionRules.levels.indexOfLast { safeXp >= it.thresholdXp }
            .coerceAtLeast(0)
        val current = ProgressionRules.levels[currentIndex]
        val next = ProgressionRules.levels.getOrNull(currentIndex + 1)
        val earnedLevels = ProgressionRules.levels.take(currentIndex + 1)
        val selectedTitle = earnedLevels.firstOrNull { it.key == selectedLevelKey } ?: current
        val progress = if (next == null) {
            1f
        } else {
            val span = next.thresholdXp - current.thresholdXp
            ((safeXp - current.thresholdXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }
        return ProgressionState(
            rulesVersion = ProgressionRules.VERSION,
            totalXp = safeXp,
            currentLevel = current,
            selectedTitle = selectedTitle,
            nextLevel = next,
            progressFraction = progress,
            xpToNextLevel = next?.let { (it.thresholdXp - safeXp).coerceAtLeast(0) },
            earnedLevels = earnedLevels,
            recentEvents = events
                .asSequence()
                .filter { it.points > 0 }
                .sortedByDescending(XpEventRecord::createdAtMs)
                .take(recentLimit.coerceAtLeast(0))
                .toList(),
        )
    }
}
