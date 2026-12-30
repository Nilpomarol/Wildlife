package com.wildlife.feasibility.ui.screens.celebration

import androidx.test.core.app.ApplicationProvider
import com.wildlife.feasibility.ChosenGoal
import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.data.Account
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.News
import com.wildlife.feasibility.data.NewsType
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.PlaceName
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.testObservation
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.game.nextCelebration
import com.wildlife.feasibility.ui.screens.records.records

/** Celebrations of invented sightings with the real catalogue, made the way the app makes them. */
internal class SampleNews {
    private val catalogue = Catalogue(ApplicationProvider.getApplicationContext())
    private val content = catalogue.gameContent()
    private val guide = content.guides.first { it.regionKey == MEDITERRANEAN }
    private var lastId = 0L

    /** Species of the Mediterranean album that are neither Essentials nor Icons. */
    val ordinary = catalogue.taxa(MEDITERRANEAN).map { it.taxonId } - guide.essentials.toSet() - guide.icons.toSet() - ROBIN
    val lessSeen = ordinary.first { guide.rarity[it] == EncounterRarity.VERY_RARE }
    val common = ordinary.first { guide.rarity[it] == EncounterRarity.COMMON }
    val essentials = guide.essentials.toList()
    val icons = guide.icons.toList()
    val longestName = catalogue.taxa(MEDITERRANEAN).filter { it.taxonId in ordinary }.maxBy { it.commonName.length }.taxonId
    /** The smallest series of the Mediterranean and its species. */
    val smallSeries: Pair<String, List<Long>> by lazy {
        val empty = Snapshot(null, emptyList(), content, calculateProgress(emptyList(), content))
        records(empty, catalogue).albums.first { it.regionKey == MEDITERRANEAN }.series.filter { it.total > 2 }.minBy { it.total }
            .let { series -> series.series.key to series.entries.map { it.taxonId } }
    }
    val african = catalogue.taxa(AFRICA).map { it.taxonId }
    private val africanPlace = content.placeRegions.entries.first { it.value == AFRICA }.key
    private val placeWithoutAlbum = content.placeRegions.entries.first { (_, region) -> content.guides.none { it.regionKey == region } }.key

    fun seen(taxonId: Long?, day: String = "2026-12-20", photo: Boolean = true, place: Long = SPAIN): Observation {
        val id = ++lastId
        return testObservation(id, taxonId, place).copy(
            observedOn = day, qualityGrade = "needs_id", iconicTaxon = "Aves",
            scientificName = if (taxonId == null) "Anatidae" else "Species $taxonId",
            latitude = 41.4.takeIf { place == SPAIN }, longitude = 2.2.takeIf { place == SPAIN },
            photoUrl = "https://photos.test/$id/medium.jpg".takeIf { photo },
        )
    }

    fun inAfrica(taxonId: Long, day: String = "2024-08-02") = seen(taxonId, day, place = africanPlace)
    fun withoutAlbum(taxonId: Long, day: String = "2024-08-02") = seen(taxonId, day, place = placeWithoutAlbum)

    /** @param confirmed also have to be in [before], where they are not research grade yet. */
    fun celebrate(
        before: List<Observation>, new: List<Observation> = emptyList(), confirmed: List<Observation> = emptyList(),
        historySeen: Boolean = true, recordsOf: List<Observation>? = null,
    ): CelebrationUi? = steps(before, new, confirmed, historySeen, recordsOf)?.first()

    fun steps(
        before: List<Observation>, new: List<Observation> = emptyList(), confirmed: List<Observation> = emptyList(),
        historySeen: Boolean = true, recordsOf: List<Observation>? = null, goal: ChosenGoal? = null,
    ): List<CelebrationUi>? {
        val all = (before + new).map { if (it in confirmed) it.copy(qualityGrade = "research") else it }
            .sortedByDescending(Observation::observedOn)
        val news = new.map { News(it.id, NewsType.PUBLIC) } + confirmed.map { News(it.id, NewsType.RESEARCH_GRADE) }
        val account = Account(1, "ocell", lastSyncedAtMs = 1, lastFullSyncAtMs = 1, historySeen = historySeen)
        val shown = recordsOf ?: all
        val records = records(
            Snapshot(account, shown, content, calculateProgress(shown, content)), catalogue,
            placeNames = mapOf("41.40,2.20" to PlaceName("41.40,2.20", "ca", "Sant Cugat del Vallès", null, null, null)),
            chosenGoal = goal,
        )
        return celebrationUi(nextCelebration(account, all, news) { content }!!, records)
    }

    companion object {
        const val MEDITERRANEAN = "mediterranean_europe"
        const val AFRICA = "east_africa"
        const val ROBIN = 13094L
        const val LYNX = 41975L
        const val SPAIN = 6774L
    }
}
