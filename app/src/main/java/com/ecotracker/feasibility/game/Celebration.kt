package com.wildlife.feasibility.game

import com.wildlife.feasibility.data.Account
import com.wildlife.feasibility.data.News
import com.wildlife.feasibility.data.NewsType
import com.wildlife.feasibility.data.Observation

/** One observation with good news, and the XP that the news brought. */
data class CelebratedSighting(
    val observation: Observation,
    /** It has just become public. Otherwise it was already known, and is now Research Grade. */
    val isNew: Boolean,
    val rewards: List<Reward>,
) {
    val isResearchGrade: Boolean get() = observation.qualityGrade == "research"
    val xp: Int get() = rewards.sumOf(Reward::xp)
}

sealed interface Celebration {
    val progress: Progress

    /** Shown once after linking: everything observed before then, as a single summary. */
    data class History(val observationCount: Int, override val progress: Progress) : Celebration

    data class Sightings(
        /** Newest first. Never empty. */
        val sightings: List<CelebratedSighting>,
        override val progress: Progress,
        val news: List<News>,
    ) : Celebration {
        val xp: Int get() = sightings.sumOf(CelebratedSighting::xp)
    }
}

/** The next thing to show the user, or null when there is nothing new. */
fun nextCelebration(
    account: Account?,
    observations: List<Observation>,
    news: List<News>,
    content: () -> GameContent,
): Celebration? {
    if (account?.lastFullSyncAtMs == null || observations.isEmpty()) return null
    if (!account.historySeen) {
        return Celebration.History(observations.size, calculateProgress(observations, content()))
    }
    if (news.isEmpty()) return null

    val progress = calculateProgress(observations, content())
    val rewards = progress.rewards.groupBy(Reward::observationId)
    val typesById = news.groupBy(News::observationId) { it.type }
    val sightings = observations.sortedByDescending(Observation::id).mapNotNull { observation ->
        val types = typesById[observation.id] ?: return@mapNotNull null
        val isNew = NewsType.PUBLIC in types
        // The community can withdraw Research Grade before the user opens the app.
        if (!isNew && observation.qualityGrade != "research") return@mapNotNull null
        CelebratedSighting(
            observation = observation,
            isNew = isNew,
            rewards = rewards[observation.id].orEmpty()
                .filter { isNew || it.type == RewardType.RESEARCH_GRADE },
        )
    }
    return if (sightings.isEmpty()) null else Celebration.Sightings(sightings, progress, news)
}
