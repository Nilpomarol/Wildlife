package com.wildlife.feasibility.ui.screens.records

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.data.hasExactPlace
import com.wildlife.feasibility.ui.album.AreaMap
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.SpeciesCard
import com.wildlife.feasibility.ui.album.UserPhoto
import com.wildlife.feasibility.ui.screens.collection.AlbumBackground
import com.wildlife.feasibility.ui.screens.collection.BackOverPicture
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.screens.collection.partText
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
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
    val phone = LocalConfiguration.current
    val rowWidth = (phone.screenWidthDp - 2 * WildlifeSpacing.Screen.value) / PHOTO_HEIGHT
    val days = remember(outing) { outing.sightings.filter { it.card != null }.groupBy { it.day!! } }
    val areas = remember(outing, records) { records.areas(outing.sightings) }
    val notInAlbum = outing.sightings.filter { it.card == null }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
        item("photo") {
            if (outing.best.photoUrl == null) {
                // Room for the back button.
                Spacer(Modifier.statusBarsPadding().height(AlbumDimens.Target + WildlifeSpacing.Small))
            } else {
                val height = when {
                    phone.orientation == Configuration.ORIENTATION_LANDSCAPE -> 240.dp
                    phone.smallestScreenWidthDp < 400 -> 360.dp
                    else -> 460.dp
                }
                UserPhoto(outing.best.photoUrl, outing.best.group, Modifier.fillMaxWidth().height(height), large = true)
            }
        }
        item("title") {
            Column(
                Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Screen),
                verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
            ) {
                Text(outing.title(), Modifier.semantics { heading() }, style = AlbumTheme.type.pageTitleLarge)
                Text(outing.dates(), style = AlbumTheme.type.lead)
                Text(outing.counts(), style = AlbumTheme.type.body)
            }
        }
        if (outing.new.isNotEmpty()) item("new") { NewSpecies(outing.new, actions) }
        if (areas.size > 1) {
            item("map") {
                SectionHeader(stringResource(R.string.outing_map))
                AreaMap(
                    areas, pluralStringResource(R.plurals.outing_map_description, areas.size, areas.size),
                    stringResource(
                        if (outing.sightings.all { it.observation.hasExactPlace }) R.string.region_map_note
                        else R.string.species_map_approximate,
                    ),
                )
            }
        }
        for ((day, sightings) in days) {
            item("day-$day") { DayHeading(outing, day, sightings) }
            val (told, others) = sightings.filter { it.photoUrl != null }.partition { it.observation.note != null }
            items(told, key = Sighting::uuid) { NoteCard(it, actions.onSighting) }
            items(photoRows(others.map(Sighting::ratio), rowWidth), key = { "$day-${it.first}" }) { row ->
                PhotoRow(others.slice(row), rowWidth, actions.onSighting)
            }
            item("names-$day") { Names(sightings, actions.onSighting) }
        }
        if (notInAlbum.isNotEmpty()) {
            item("not-in-album") { SectionHeader(stringResource(R.string.outing_not_in_album)) }
            items(notInAlbum, key = Sighting::uuid) { NotInAlbumRow(it, actions.onSighting) }
        }
    }
}

@Composable
private fun NewSpecies(new: List<Sighting>, actions: RecordsActions) {
    // Where there is no album yet, they cannot be new in it.
    SectionHeader(stringResource(if (new.any { it.regionKey != null }) R.string.outing_new else R.string.outing_first_time))
    LazyRow(
        contentPadding = PaddingValues(horizontal = WildlifeSpacing.Screen),
        horizontalArrangement = Arrangement.spacedBy(AlbumDimens.GridColumnGap),
    ) {
        items(new, key = Sighting::uuid) { sighting ->
            val card = sighting.card!!
            SpeciesCard(
                // The photo of that day, not the best one.
                card.copy(photoUrl = sighting.photoUrl ?: card.photoUrl),
                { actions.onSpecies(card.taxonId, card.name, sighting.regionKey) },
                Modifier.padding(bottom = WildlifeSpacing.Micro).width(118.dp),
            )
        }
    }
}

@Composable
private fun DayHeading(outing: RecordOuting, day: LocalDate, sightings: List<Sighting>) {
    if (outing.days == 1) return SectionHeader(stringResource(R.string.outing_sightings))
    val number = ChronoUnit.DAYS.between(outing.firstDay, day).toInt() + 1
    val place = sightings.mapNotNull(Sighting::placeName).groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
    Column {
        SectionHeader(stringResource(R.string.outing_day, number))
        Text(
            listOfNotNull(place, day.partText("dMMMM", appLocale())).joinToString(),
            Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(bottom = WildlifeSpacing.Card),
            style = AlbumTheme.type.body,
            color = AlbumTheme.colors.inkSoft,
        )
    }
}

/** A photo with what the user wrote about it. */
@Composable
private fun NoteCard(sighting: Sighting, onSighting: (String) -> Unit) {
    val colors = AlbumTheme.colors
    Column(
        Modifier
            .padding(horizontal = WildlifeSpacing.Screen)
            .padding(bottom = AlbumDimens.GridRowGap)
            .fillMaxWidth()
            .shadow(AlbumDimens.CardElevation, AlbumShapes.CardTwo)
            .background(colors.card, AlbumShapes.CardTwo)
            .clip(AlbumShapes.CardTwo)
            .clickable(onClickLabel = stringResource(R.string.species_open_sighting), role = Role.Button) {
                onSighting(sighting.uuid)
            }
            .padding(7.dp),
    ) {
        UserPhoto(
            sighting.photoUrl, sighting.group,
            Modifier.fillMaxWidth().aspectRatio(sighting.ratio.coerceAtLeast(1f)).clip(AlbumShapes.CardTwoPhoto), large = true,
        )
        Column(Modifier.padding(WildlifeSpacing.Small)) {
            Text(sighting.title(), style = AlbumTheme.type.cardNameTwo.styled(sighting), color = colors.onCard)
            Text(
                sighting.observation.note.orEmpty(), Modifier.padding(top = WildlifeSpacing.Micro),
                style = AlbumTheme.type.body, color = colors.onCard,
            )
        }
    }
}

@Composable
private fun PhotoRow(photos: List<Sighting>, rowWidth: Float, onSighting: (String) -> Unit) = Row(
    Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(bottom = 6.dp).fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
) {
    photos.forEach { sighting ->
        UserPhoto(
            sighting.photoUrl, sighting.group,
            Modifier
                .weight(sighting.ratio)
                .aspectRatio(sighting.ratio)
                .clip(AlbumShapes.Card)
                .clickable(onClickLabel = stringResource(R.string.species_open_sighting), role = Role.Button) {
                    onSighting(sighting.uuid)
                },
            description = sighting.title(),
        )
    }
    // A last row with little in it would be much higher than the others.
    val missing = rowWidth / 1.25f - photos.map(Sighting::ratio).sum()
    if (missing > 0.05f) Spacer(Modifier.weight(missing))
}

/** Everything seen that day, once each. The new ones in bold. */
@Composable
private fun Names(sightings: List<Sighting>, onSighting: (String) -> Unit) {
    val species = remember(sightings) {
        sightings.groupBy { it.card!!.taxonId }.values.map { own -> own.firstOrNull(Sighting::first) ?: own.first() }
    }
    Text(
        buildAnnotatedString {
            species.forEachIndexed { i, sighting ->
                if (i > 0) append(", ")
                withLink(LinkAnnotation.Clickable(sighting.uuid) { onSighting(sighting.uuid) }) {
                    withStyle(
                        SpanStyle(
                            fontWeight = if (sighting.first) FontWeight.Bold else null,
                            fontStyle = if (sighting.nameIsScientific) FontStyle.Italic else null,
                        ),
                    ) { append(sighting.name.orEmpty()) }
                }
            }
        },
        Modifier.padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Small),
        style = AlbumTheme.type.body.copy(lineHeight = AlbumTheme.type.lead.lineHeight),
    )
}

/** An animal without a card, with the reason. */
@Composable
private fun NotInAlbumRow(sighting: Sighting, onSighting: (String) -> Unit) = Row(
    Modifier
        .fillMaxWidth()
        .height(IntrinsicSize.Min)
        .clickable(onClickLabel = stringResource(R.string.species_open_sighting), role = Role.Button) {
            onSighting(sighting.uuid)
        }
        .padding(horizontal = WildlifeSpacing.Screen, vertical = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(14.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    UserPhoto(sighting.photoUrl, sighting.group, Modifier.size(64.dp).clip(AlbumShapes.Card))
    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
        Column {
            Text(sighting.title(), style = AlbumTheme.type.cardNameTwo.styled(sighting))
            Text(
                stringResource(
                    if (sighting.observation.captive) R.string.sighting_captive_reason else R.string.sighting_not_identified,
                ),
                style = AlbumTheme.type.small,
                color = AlbumTheme.colors.inkSoft,
            )
        }
    }
}

private fun androidx.compose.ui.text.TextStyle.styled(sighting: Sighting) =
    if (sighting.nameIsScientific && sighting.name != null) copy(fontStyle = FontStyle.Italic) else this

/** Very long or very high photos are cut, so that a row does not depend on one of them. */
private val Sighting.ratio: Float get() = (observation.photoRatio ?: 1.33f).coerceIn(0.7f, 1.9f)

/** About how high a row of photos is. */
private const val PHOTO_HEIGHT = 150f
