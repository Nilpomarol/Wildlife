package com.wildlife.feasibility.ui.screens.nearby

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.FilterOption
import com.wildlife.feasibility.ui.album.FilterRow
import com.wildlife.feasibility.ui.album.Rank
import com.wildlife.feasibility.ui.album.RankButton
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.SightingCard
import com.wildlife.feasibility.ui.album.WildlifeLoading
import com.wildlife.feasibility.ui.album.WildlifeMessage
import com.wildlife.feasibility.ui.album.WildlifeStrip
import com.wildlife.feasibility.ui.album.rememberSpeciesColumns
import com.wildlife.feasibility.ui.album.speciesGrid
import com.wildlife.feasibility.ui.screens.collection.AlbumBackground
import com.wildlife.feasibility.ui.screens.collection.AlbumEntry
import com.wildlife.feasibility.ui.screens.collection.GROUPS
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.partText
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import java.time.LocalDate

/** Where Nearby can lead. */
data class NearbyActions(
    val onSpecies: (AlbumEntry, regionKey: String) -> Unit = { _, _ -> },
    val onSearch: (radiusKm: Int) -> Unit = {},
    val onLocationSettings: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onProfile: () -> Unit = {},
)

/** What has been seen around here this month: `docs/style.md` §10.8. */
@Composable
fun NearbyScreen(state: NearbyUiState, actions: NearbyActions, rank: Rank = Rank.Tourist, rankProgress: Float = 0f) =
    AlbumTheme(state.results?.regionKey) {
        var chosenGroup by rememberSaveable { mutableStateOf<String?>(null) }
        val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
        val cards = rememberSpeciesColumns(2).count
        val foundColumns = rememberSpeciesColumns(3)
        AlbumBackground {
            LazyColumn(
                Modifier.fillMaxSize().statusBarsPadding(),
                contentPadding = PaddingValues(bottom = WildlifeSpacing.Large),
            ) {
                item("title") {
                    Row(
                        Modifier.padding(start = WildlifeSpacing.Screen, end = WildlifeSpacing.Small),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.tab_nearby),
                            Modifier.weight(1f).semantics { heading() },
                            style = AlbumTheme.type.pageTitle,
                        )
                        RankButton(rank, rankProgress, actions.onProfile)
                    }
                }
                val results = state.results
                if (results == null) {
                    item("state") { NoResults(state, actions) }
                    return@LazyColumn
                }
                val groups = GROUPS.filter { (key, _) ->
                    results.toFind.any { it.entry.card.group == key } || results.found.any { it.card.group == key }
                }
                val group = chosenGroup.takeIf { chosen -> groups.any { it.first == chosen } }
                val toFind = results.toFind.filter { group == null || it.entry.card.group == group }
                val found = results.found.filter { group == null || it.card.group == group }

                item("strip") { ResultsStrip(state, results, actions) }
                if (results.toFind.isEmpty()) item("nothing-new") { NothingNew(results, actions) }
                else item("intro") { Intro(results) }
                if (groups.size > 1) item("groups") {
                    FilterRow(
                        listOf(FilterOption(stringResource(R.string.all))) +
                            groups.map { (key, name) -> FilterOption(stringResource(name), key) },
                        selected = groups.indexOfFirst { it.first == group } + 1,
                        onSelect = { chosenGroup = groups.getOrNull(it - 1)?.first },
                        modifier = Modifier.padding(vertical = WildlifeSpacing.Small),
                    )
                }
                toFind(toFind, cards, firstIsLarge = !landscape) { actions.onSpecies(it.entry, results.regionKey) }
                if (found.isNotEmpty()) {
                    item("found") { SectionHeader(stringResource(R.string.nearby_found)) }
                    speciesGrid("found", found.map(AlbumEntry::card), foundColumns) { card ->
                        actions.onSpecies(found.first { it.taxonId == card.taxonId }, results.regionKey)
                    }
                }
            }
        }
    }

private fun LazyListScope.toFind(
    species: List<Reported>, columns: Int, firstIsLarge: Boolean, onSpecies: (Reported) -> Unit,
) {
    val row = Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(bottom = AlbumDimens.GridTwoRowGap)
    val large = if (firstIsLarge) species.take(1) else emptyList()
    items(large, key = { it.entry.taxonId }) { ReportedCard(it, { onSpecies(it) }, row.fillMaxWidth(), large = true) }
    items(species.drop(large.size).chunked(columns), key = { it.first().entry.taxonId }) { cards ->
        Row(
            row.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(AlbumDimens.GridTwoColumnGap),
        ) {
            cards.forEach { ReportedCard(it, { onSpecies(it) }, Modifier.weight(1f).fillMaxHeight()) }
            repeat(columns - cards.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** A real photo, because the aim is to recognise the animal. */
@Composable
private fun ReportedCard(species: Reported, onClick: () -> Unit, modifier: Modifier, large: Boolean = false) {
    val card = species.entry.card
    SightingCard(
        photoUrl = species.photo?.run { if (large) largeUrl else url },
        group = card.group,
        silhouette = card.silhouette,
        title = card.name,
        highlight = if (species.inGoal) stringResource(R.string.nearby_in_goal) else null,
        lines = listOf(
            pluralStringResource(R.plurals.nearby_observations, species.observations, species.observations),
            species.photo?.let { stringResource(R.string.nearby_photo_by, it.credit) }
                ?: stringResource(R.string.nearby_no_photo),
        ),
        onClickLabel = stringResource(R.string.sighting_open_species),
        onClick = onClick,
        modifier = modifier,
        photoRatio = 1.4f,
        titleStyle = if (large) AlbumTheme.type.cardNameLarge else AlbumTheme.type.cardNameTwo,
    )
}

@Composable
private fun Intro(results: NearbyResults) {
    val text = Modifier.padding(horizontal = WildlifeSpacing.Screen)
    Text(
        pluralStringResource(
            R.plurals.nearby_to_find, results.toFind.size, results.radiusKm, results.monthName(), results.toFind.size,
        ),
        text.padding(top = WildlifeSpacing.Small),
        style = AlbumTheme.type.body,
    )
    Text(
        stringResource(if (results.toFind.any(Reported::inGoal)) R.string.nearby_order_goal else R.string.nearby_order),
        text.padding(top = WildlifeSpacing.Micro),
        style = AlbumTheme.type.small,
        color = AlbumTheme.colors.inkSoft,
    )
}

/** The user has them all, or there are none. Either way it can look further. */
@Composable
private fun NothingNew(results: NearbyResults, actions: NearbyActions) = WildlifeMessage(
    stringResource(if (results.found.isEmpty()) R.string.nearby_none_title else R.string.nearby_all_title),
    if (results.found.isEmpty()) stringResource(R.string.nearby_none, results.radiusKm)
    else pluralStringResource(R.plurals.nearby_all, results.found.size, results.found.size, results.radiusKm),
    action = stringResource(R.string.nearby_further, NEARBY_FAR_KM).takeIf { results.radiusKm < NEARBY_FAR_KM },
    onAction = { actions.onSearch(NEARBY_FAR_KM) },
)

/** Over earlier results: that it is looking again, or why it could not. */
@Composable
private fun ResultsStrip(state: NearbyUiState, results: NearbyResults, actions: NearbyActions) {
    val place = Modifier.padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Small)
    val problem = state.problem
    if (state.searching) WildlifeStrip(AlbumIcons.Clock, stringResource(R.string.nearby_searching), place)
    else if (problem != null) WildlifeStrip(
        if (problem == NearbyProblem.CONNECTION) AlbumIcons.Offline else AlbumIcons.Compass,
        stringResource(
            when (problem) {
                NearbyProblem.DENIED -> R.string.nearby_old_denied
                NearbyProblem.NO_LOCATION -> R.string.nearby_old_no_location
                NearbyProblem.NO_ALBUM -> R.string.nearby_old_no_album
                NearbyProblem.CONNECTION -> R.string.nearby_old_connection
            },
            results.searchedOn.partText("dMMMM", appLocale()),
        ),
        place,
        action = stringResource(problem.action),
        onAction = { solve(problem, actions) },
    )
}

/** The page before the first results. */
@Composable
private fun NoResults(state: NearbyUiState, actions: NearbyActions) {
    val problem = state.problem
    when {
        state.failed -> WildlifeMessage(
            stringResource(R.string.nearby_failed_title), stringResource(R.string.album_failed),
            action = stringResource(R.string.retry), onAction = actions.onRetry,
        )
        state.searching -> WildlifeLoading(stringResource(R.string.nearby_searching))
        state.loading -> WildlifeLoading(stringResource(R.string.nearby_loading))
        problem != null -> WildlifeMessage(
            stringResource(
                when (problem) {
                    NearbyProblem.DENIED -> R.string.nearby_denied_title
                    NearbyProblem.NO_LOCATION -> R.string.nearby_no_location_title
                    NearbyProblem.NO_ALBUM -> R.string.nearby_no_album_title
                    NearbyProblem.CONNECTION -> R.string.nearby_connection_title
                },
            ),
            stringResource(
                when (problem) {
                    NearbyProblem.DENIED -> R.string.nearby_denied
                    NearbyProblem.NO_LOCATION -> R.string.nearby_no_location
                    NearbyProblem.NO_ALBUM -> R.string.nearby_no_album
                    NearbyProblem.CONNECTION -> R.string.nearby_connection
                },
            ),
            action = stringResource(problem.action), onAction = { solve(problem, actions) },
        )
        else -> {
            WildlifeMessage(
                stringResource(R.string.nearby_first_title), stringResource(R.string.nearby_first, NEARBY_KM),
                action = stringResource(R.string.nearby_use_location), onAction = { actions.onSearch(NEARBY_KM) },
            )
            Text(
                stringResource(R.string.nearby_privacy),
                Modifier.padding(horizontal = WildlifeSpacing.Screen),
                style = AlbumTheme.type.small,
                color = AlbumTheme.colors.inkSoft,
            )
        }
    }
}

/** Android does not ask again after a second no, so the way back is in the settings. */
private val NearbyProblem.action
    get() = if (this == NearbyProblem.DENIED) R.string.nearby_open_settings else R.string.retry

private fun solve(problem: NearbyProblem, actions: NearbyActions) =
    if (problem == NearbyProblem.DENIED) actions.onLocationSettings() else actions.onSearch(NEARBY_KM)

@Composable
private fun NearbyResults.monthName(): String = LocalDate.of(2024, month, 1).partText("LLLL", appLocale())
