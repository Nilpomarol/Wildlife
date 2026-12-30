package com.wildlife.feasibility.ui.screens.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AWARD_STARS
import com.wildlife.feasibility.ui.album.Award
import com.wildlife.feasibility.ui.album.AwardBadge
import com.wildlife.feasibility.ui.album.AwardEmblem
import com.wildlife.feasibility.ui.album.AwardStar
import com.wildlife.feasibility.ui.album.Carousel
import com.wildlife.feasibility.ui.album.MonthStrip
import com.wildlife.feasibility.ui.album.ProgressBar
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.SpeciesCard
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.album.WildlifeSheet
import com.wildlife.feasibility.ui.album.regionName
import com.wildlife.feasibility.ui.album.rememberSpeciesColumns
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.longText
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.screens.collection.text
import com.wildlife.feasibility.ui.screens.records.RecordsActions
import com.wildlife.feasibility.ui.screens.records.RecordsPage
import com.wildlife.feasibility.ui.screens.records.RecordsUiState
import com.wildlife.feasibility.ui.screens.records.title
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** Every award, by what it is about and always in the same place. */
@Composable
fun AwardsScreen(state: RecordsUiState, actions: RecordsActions) =
    RecordsPage(stringResource(R.string.awards_title), state, actions) { records ->
        val columns = rememberSpeciesColumns(3).count
        val groups = remember(records) { records.awards.groupBy { it.award.group }.toSortedMap() }
        var open by remember { mutableStateOf<AwardProgress?>(null) }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
            item("stars") {
                Text(
                    records.awards.starsText(), Modifier.padding(horizontal = WildlifeSpacing.Screen),
                    style = AlbumTheme.type.label, color = AlbumTheme.colors.number,
                )
            }
            for ((group, own) in groups) {
                item(group) {
                    SectionHeader(stringResource(group.title))
                    Text(
                        stringResource(group.text), Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(bottom = WildlifeSpacing.Card),
                        style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft,
                    )
                }
                itemsIndexed(own.chunked(columns), key = { i, _ -> "$group-$i" }) { i, row ->
                    Row(
                        Modifier
                            .padding(horizontal = WildlifeSpacing.Screen)
                            .padding(top = if (i == 0) 0.dp else WildlifeSpacing.Screen),
                        Arrangement.spacedBy(WildlifeSpacing.Small),
                    ) {
                        row.forEach { award -> Badge(award, Modifier.weight(1f)) { open = award } }
                        if (row.size < columns) Spacer(Modifier.weight((columns - row.size).toFloat()))
                    }
                }
            }
        }
        open?.let { AwardSheet(it, actions) { open = null } }
    }

/** The ones with the most stars and the closest to the next, to slide sideways. */
@Composable
internal fun Awards(awards: List<AwardProgress>, actions: RecordsActions) {
    var open by remember { mutableStateOf<AwardProgress?>(null) }
    val best = remember(awards) { awards.closestFirst().take(FEW) }
    Carousel(
        best, { "${it.award}-${it.regionKey}" }, AlbumDimens.CarouselSmall,
        onAll = actions.onAwards.takeIf { awards.size > FEW },
    ) { award, modifier ->
        Badge(award, modifier) { open = award }
    }
    open?.let { AwardSheet(it, actions) { open = null } }
}

/** How many stars the user has. */
@Composable
internal fun List<AwardProgress>.starsText() = stringResource(R.string.award_stars, sumOf(AwardProgress::stars), size * AWARD_STARS)

@Composable
private fun Badge(award: AwardProgress, modifier: Modifier, onClick: () -> Unit) = AwardBadge(
    award.award, award.stars, award.next?.let { it.done to it.total }, modifier, award.next?.name?.let { stringResource(it) }, award.regionKey, onClick,
)

@Composable
internal fun AwardProgress.title(): String = regionKey?.let { regionName(it) } ?: stringResource(award.title)

/** Where or with what the user got the furthest. */
@Composable
internal fun AwardProgress.detail(): String? = place?.title() ?: friend?.title() ?: day?.longText(appLocale()) ?: year?.toString()

@Composable
private fun AwardSheet(award: AwardProgress, actions: RecordsActions, onDismiss: () -> Unit) =
    WildlifeSheet(award.title(), onDismiss, opensFully = true) { AwardExplained(award, actions) }

/** What an award counts, what each star needs, and what counts already or is still missing. */
@Composable
internal fun AwardExplained(award: AwardProgress, actions: RecordsActions) = Column(
    verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card),
) {
    val detail = award.detail()
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(WildlifeSpacing.Screen), Alignment.CenterVertically) {
        AwardEmblem(award.award, award.stars, Modifier.size(AlbumDimens.CarouselSmall), award.regionKey)
        Column(Modifier.weight(1f), Arrangement.spacedBy(WildlifeSpacing.Small)) {
            Text(stringResource(award.award.text), style = AlbumTheme.type.body)
            if (detail != null) Text(stringResource(R.string.award_closest, detail), style = AlbumTheme.type.label)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small)) {
        award.steps.forEach { Step(award.award, it, isNext = it == award.next) }
    }
    if (award.months.any { it > 0 }) MonthStrip(award.months, stringResource(R.string.place_months), appLocale())
    if (award.regions.isNotEmpty()) Text(award.regions.map { it.text() }.joinToString(), style = AlbumTheme.type.label)
    val shown = award.missing.ifEmpty { award.species }
    if (shown.isNotEmpty()) {
        Text(
            stringResource(if (award.missing.isEmpty()) R.string.award_counting else R.string.award_missing), style = AlbumTheme.type.cardNameTwo,
        )
        Carousel(shown, { it.card.taxonId }, AlbumDimens.CarouselSmall, Modifier.acrossSheet()) { (card, regionKey), modifier ->
            SpeciesCard(card, { actions.onSpecies(card.taxonId, card.name, regionKey) }, modifier, oneLine = true)
        }
    }
    val see: Pair<String, () -> Unit>? = when {
        award.regionKey != null -> award.title() to { actions.onRegion(award.regionKey) }
        award.place != null -> award.place.title() to { actions.onPlace(award.place.id) }
        else -> null
    }
    if (see != null) WildlifeButton(stringResource(R.string.award_see, see.first), see.second, secondary = true)
}

/** What one star needs. Only the next one has a bar. */
@Composable
private fun Step(award: Award, step: AwardStep, isNext: Boolean) = Row(
    Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, Arrangement.spacedBy(WildlifeSpacing.Small), Alignment.CenterVertically,
) {
    AwardStar(step.won, Modifier.size(AlbumDimens.SmallIcon))
    Column(Modifier.weight(1f), Arrangement.spacedBy(WildlifeSpacing.Micro)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(WildlifeSpacing.Small)) {
            Text(
                step.name?.let { stringResource(it) } ?: pluralStringResource(award.unit, step.total, step.total),
                Modifier.weight(1f), style = AlbumTheme.type.label,
            )
            Text(
                if (step.won) stringResource(R.string.award_earned) else stringResource(R.string.count_of, step.done, step.total),
                style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft,
            )
        }
        if (isNext) ProgressBar(step.part)
    }
}

/** To the edges of the sheet, because a carousel brings its own margin. */
private fun Modifier.acrossSheet() = layout { measurable, constraints ->
    val margin = WildlifeSpacing.Screen.roundToPx()
    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = constraints.maxWidth + 2 * margin))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-margin, 0) }
}
