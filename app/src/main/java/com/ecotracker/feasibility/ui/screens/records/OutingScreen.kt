package com.wildlife.feasibility.ui.screens.records

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.Carousel
import com.wildlife.feasibility.ui.album.HIGH_RATIO
import com.wildlife.feasibility.ui.album.PhotoCard
import com.wildlife.feasibility.ui.album.PhotoLabels
import com.wildlife.feasibility.ui.album.PhotoTile
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.SpeciesCard
import com.wildlife.feasibility.ui.album.StripNumber
import com.wildlife.feasibility.ui.album.TextLink
import com.wildlife.feasibility.ui.album.UserPhoto
import com.wildlife.feasibility.ui.album.WideCardRow
import com.wildlife.feasibility.ui.album.frameMark
import com.wildlife.feasibility.ui.album.rememberSpeciesColumns
import com.wildlife.feasibility.ui.screens.collection.AlbumBackground
import com.wildlife.feasibility.ui.screens.collection.BackOverPicture
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.screens.collection.partText
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * One outing, day by day: `docs/style.md` §10.2.
 *
 * @param id any of its sightings.
 */
@Composable
fun OutingScreen(id: String, state: RecordsUiState, actions: RecordsActions) {
    val outing = state.records?.outing(id)
    AlbumTheme(outing?.best?.regionKey) {
        AlbumBackground {
            if (outing != null) Page(outing, state.records, actions)
            else if (!state.loading) Gone(stringResource(R.string.outing_gone_title))
            StatusBarCover()
            BackOverPicture(actions.onBack)
        }
    }
}

@Composable
private fun Page(outing: RecordOuting, records: Records, actions: RecordsActions) {
    val days = remember(outing) { outing.sightings.groupBy { it.day!! } }
    val places = remember(outing, records) { outing.sightings.mapNotNull { records.place(it.uuid) }.distinct() }
    val columns = rememberSpeciesColumns(3).count
    LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
        item("cover") {
            CoverCard(
                outing.best, outing.title(), outing.dates(),
                listOf(
                    sightingsNumber(outing.sightings.size), speciesNumber(outing.speciesCount),
                    StripNumber(AlbumIcons.Album, outing.new.size, pluralStringResource(R.plurals.figure_first, outing.new.size)),
                ),
                actions, places.singleOrNull(),
            )
        }
        if (outing.new.isNotEmpty()) item("new") { NewSpecies(outing.new, actions) }
        if (places.size > 1) item("places") { Places(outing, places, records, actions) }
        for ((day, sightings) in days) {
            item("day-$day") { DayHeading(outing, day, sightings) }
            val (told, others) = sightings.partition { it.observation.note != null }
            items(told, key = Sighting::uuid) { NoteCard(it, actions.onSighting) }
            // One or two fill the width.
            val perRow = minOf(columns, others.size)
            items(others.chunked(maxOf(perRow, 1)), key = { "$day-${it.first().uuid}" }) { row ->
                WideCardRow(row, perRow, compact = true) { sighting, modifier -> Tile(sighting, perRow, modifier, actions.onSighting) }
            }
        }
    }
}

/** A map and, in one line under it, the names that lead to each place. */
@Composable
private fun Places(outing: RecordOuting, places: List<RecordPlace>, records: Records, actions: RecordsActions) {
    SectionHeader(stringResource(R.string.outing_map))
    SightingsMap(outing.sightings, records)
    // The text of the first one, and not its target, begins where the page does.
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = WildlifeSpacing.Small)) {
        places.forEach { TextLink(it.title(), { actions.onPlace(it.id) }, icon = AlbumIcons.Place) }
    }
}

@Composable
private fun NewSpecies(new: List<Sighting>, actions: RecordsActions) {
    // Where there is no album yet, they cannot be new in it.
    SectionHeader(stringResource(if (new.any { it.regionKey != null }) R.string.outing_new else R.string.outing_first_time))
    Carousel(new, Sighting::uuid, AlbumDimens.CarouselCard) { sighting, modifier ->
        val card = sighting.card!!
        SpeciesCard(
            // The photo of that day, not the best one.
            card.copy(photoUrl = sighting.photoUrl ?: card.photoUrl),
            { actions.onSpecies(card.taxonId, card.name, sighting.regionKey) }, modifier, oneLine = true,
        )
    }
}

@Composable
private fun DayHeading(outing: RecordOuting, day: LocalDate, sightings: List<Sighting>) {
    if (outing.days == 1) return SectionHeader(stringResource(R.string.outing_sightings))
    val number = ChronoUnit.DAYS.between(outing.firstDay, day).toInt() + 1
    val place = sightings.mapNotNull(Sighting::placeName).groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
    SectionHeader(
        "${stringResource(R.string.outing_day, number)} · ${day.partText("dMMMM", appLocale())}", detail = place.orEmpty(),
    )
}

/** A photo with what the user wrote about it. */
@Composable
private fun NoteCard(sighting: Sighting, onSighting: (String) -> Unit) = PhotoCard(
    sighting.ratio.coerceAtLeast(if (sighting.photoUrl == null) 2f else HIGH_RATIO),
    photo = {
        UserPhoto(sighting.photoUrl, sighting.group, Modifier.fillMaxSize(), large = true, silhouette = sighting.card?.silhouette)
        PhotoLabels(sighting.labels())
    },
    Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(bottom = AlbumDimens.GridRowGap).fillMaxWidth(), sighting.card?.frameMark(),
    stringResource(R.string.species_open_sighting), { onSighting(sighting.uuid) },
) {
    Column(Modifier.padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Card), Arrangement.spacedBy(WildlifeSpacing.Micro)) {
        Text(sighting.title(), style = AlbumTheme.type.cardNameTwo.styled(sighting))
        Text(sighting.observation.note.orEmpty(), style = AlbumTheme.type.body)
    }
}

/** One of the photos of a day: a square, or lower when there are only one or two. */
@Composable
private fun Tile(sighting: Sighting, perRow: Int, modifier: Modifier, onSighting: (String) -> Unit) = PhotoTile(
    sighting.photoUrl, sighting.group, sighting.title(), sighting.labels(),
    stringResource(R.string.species_open_sighting), { onSighting(sighting.uuid) },
    modifier.aspectRatio(
        when (perRow) {
            1 -> AlbumDimens.PHOTO_RATIO_COMPACT
            2 -> AlbumDimens.PHOTO_RATIO
            else -> 1f
        },
    ),
    AlbumTheme.type.cardName.styled(sighting), sighting.card,
)

/** What its photo cannot say. */
@Composable
private fun Sighting.labels(): List<String> = listOfNotNull(
    when {
        observation.captive -> R.string.sighting_captive
        card == null -> R.string.sighting_not_identified
        // With two labels, the drawing in place of the photo has no room.
        first && photoUrl != null -> R.string.sighting_new
        else -> null
    },
    R.string.species_no_photo.takeIf { photoUrl == null },
).map { stringResource(it) }
