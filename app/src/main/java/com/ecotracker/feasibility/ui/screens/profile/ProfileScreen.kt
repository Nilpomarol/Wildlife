package com.wildlife.feasibility.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.GeneratedProgressionConfig
import com.wildlife.feasibility.ProgressionLevel
import com.wildlife.feasibility.R
import com.wildlife.feasibility.game.GameRules
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.Award
import com.wildlife.feasibility.ui.album.AwardBadge
import com.wildlife.feasibility.ui.album.IconCircle
import com.wildlife.feasibility.ui.album.LARGE_TEXT
import com.wildlife.feasibility.ui.album.ListRow
import com.wildlife.feasibility.ui.album.ProgressBar
import com.wildlife.feasibility.ui.album.Rank
import com.wildlife.feasibility.ui.album.RankEmblem
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.album.WildlifeLoading
import com.wildlife.feasibility.ui.album.WildlifeMessage
import com.wildlife.feasibility.ui.album.regionName
import com.wildlife.feasibility.ui.album.rememberSpeciesColumns
import com.wildlife.feasibility.ui.album.speciesGrid
import com.wildlife.feasibility.ui.screens.collection.AlbumBackground
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.screens.collection.text
import com.wildlife.feasibility.ui.screens.records.GoalHeader
import com.wildlife.feasibility.ui.screens.records.GroupHeader
import com.wildlife.feasibility.ui.screens.records.Records
import com.wildlife.feasibility.ui.screens.records.RecordsActions
import com.wildlife.feasibility.ui.screens.records.RecordsPage
import com.wildlife.feasibility.ui.screens.records.RecordsUiState
import com.wildlife.feasibility.ui.screens.records.title
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import java.text.NumberFormat

/** The user's card: `docs/style.md` §10.9. */
@Composable
fun ProfileScreen(state: RecordsUiState, actions: RecordsActions, nowMs: Long = System.currentTimeMillis()) = AlbumTheme {
    AlbumBackground {
        Column(Modifier.statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = WildlifeSpacing.Micro, vertical = WildlifeSpacing.Micro),
                Arrangement.SpaceBetween,
            ) {
                IconCircle(AlbumIcons.Back, stringResource(R.string.back), actions.onBack)
                IconCircle(AlbumIcons.Settings, stringResource(R.string.settings_title), actions.onSettings)
            }
            when {
                state.failed -> WildlifeMessage(
                    stringResource(R.string.profile_failed_title), stringResource(R.string.album_failed),
                    action = stringResource(R.string.retry), onAction = actions.onRetry,
                )
                state.records == null -> WildlifeLoading(stringResource(R.string.profile_loading))
                else -> Card(state, state.records, actions, nowMs)
            }
        }
    }
}

@Composable
private fun Card(state: RecordsUiState, records: Records, actions: RecordsActions, nowMs: Long) {
    val columns = rememberSpeciesColumns(3)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
        item("rank") { RankHeader(state) }
        if (state.login == null) {
            item("link") {
                WildlifeButton(
                    stringResource(R.string.begin_link), actions.onLink,
                    Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Section),
                )
            }
        }
        item("ranks") { Ranks(state.rank) }
        if (records.sightings.isEmpty()) return@LazyColumn
        item("figures") { Figures(state, records, actions) }
        records.goal?.let { goal ->
            item("goal") { GoalHeader(goal, actions) }
            speciesGrid("goal", goal.missing.take(3).map { it.card }, columns) {
                actions.onSpecies(it.taxonId, it.name, goal.regionKey)
            }
        }
        item("awards") {
            val earned = records.awards.count(AwardProgress::earned)
            SectionHeader(
                stringResource(R.string.awards_title),
                action = stringResource(R.string.count_of, earned, records.awards.size), onAction = actions.onAwards,
            )
        }
        awardGrid("awards", records.awards.take(FIRST_AWARDS), columns.count, actions)
        if (state.progress != null) {
            item("xp") { XpSources(xpSources(state.progress.rewards)) }
        }
        item("statistics") {
            WildlifeButton(
                stringResource(R.string.statistics_all), actions.onStatistics,
                Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Section), secondary = true,
            )
        }
        item("data") {
            ListRow(
                stringResource(R.string.data_title), ageText(state.dataAge(nowMs)),
                Modifier.padding(top = WildlifeSpacing.Screen), onClick = actions.onData,
            )
        }
    }
}

@Composable
private fun RankHeader(state: RecordsUiState) = Column(
    Modifier.fillMaxWidth().padding(horizontal = WildlifeSpacing.Screen),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro),
) {
    RankEmblem(state.rank, Modifier.size(216.dp).onCard(), state.rankProgress)
    Text(
        stringResource(state.title.title), Modifier.padding(top = WildlifeSpacing.Small).semantics { heading() },
        style = AlbumTheme.type.pageTitleLarge, textAlign = TextAlign.Center,
    )
    val progress = state.progress
    if (progress == null || state.records?.sightings.isNullOrEmpty()) {
        Text(stringResource(R.string.profile_begin), style = AlbumTheme.type.body, textAlign = TextAlign.Center)
        return@Column
    }
    Text(stringResource(R.string.xp, number(progress.xp)), style = AlbumTheme.type.lead)
    val next = progress.nextLevel ?: return@Column
    Text(
        stringResource(
            R.string.xp_to_next, number(progress.xpToNextLevel ?: 0),
            stringResource(Rank.of(next.key).title).lowercase(appLocale()),
        ),
        style = AlbumTheme.type.body, color = AlbumTheme.colors.inkSoft, textAlign = TextAlign.Center,
    )
}

/** A light ring, because the sky of one emblem is almost the colour of the page. */
@Composable
internal fun Modifier.onCard() = background(AlbumTheme.colors.card, CircleShape).padding(3.dp)

/** Every rank, the ones still to come in grey. It opens at the one the user has. */
@Composable
private fun Ranks(current: Rank) = LazyRow(
    Modifier.padding(top = WildlifeSpacing.Section),
    rememberLazyListState((current.ordinal - 1).coerceAtLeast(0)),
    contentPadding = PaddingValues(horizontal = WildlifeSpacing.Screen),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
) {
    items(GeneratedProgressionConfig.levels, key = ProgressionLevel::key) { level ->
        val rank = Rank.of(level.key)
        val reached = rank <= current
        val colors = AlbumTheme.colors
        val xp = stringResource(R.string.xp, number(level.thresholdXp))
        val name = stringResource(rank.title)
        val spoken = (if (reached) name else stringResource(R.string.rank_not_reached, name)) + ". $xp"
        val now = stringResource(R.string.rank_now)
        Column(
            Modifier
                .width(92.dp * LocalDensity.current.fontScale.coerceAtLeast(1f))
                .clearAndSetSemantics {
                    contentDescription = spoken
                    if (rank == current) stateDescription = now
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val edge = if (rank == current) Modifier.border(AlbumDimens.Outline, colors.ink, CircleShape) else Modifier
            RankEmblem(
                rank, Modifier.size(74.dp).then(edge).padding(3.dp).then(if (reached) Modifier.onCard() else Modifier),
                reached = reached,
            )
            Text(
                name, Modifier.padding(top = WildlifeSpacing.Micro), textAlign = TextAlign.Center,
                style = AlbumTheme.type.cardName, color = if (reached) colors.ink else colors.inkSoft,
            )
            Text(number(level.thresholdXp), style = AlbumTheme.type.small, color = colors.inkSoft)
        }
    }
}

private class Figure(val number: Int, val label: String, val onClick: () -> Unit)

@Composable
private fun Figures(state: RecordsUiState, records: Records, actions: RecordsActions) {
    val year = state.today.year
    val new = records.years.firstOrNull { it.year == year }?.new ?: 0
    val figures = listOf(
        Figure(records.speciesCount, pluralStringResource(R.plurals.figure_species, records.speciesCount), actions.onStatistics),
        Figure(records.countries, pluralStringResource(R.plurals.figure_countries, records.countries), actions.onPlaces),
        Figure(new, pluralStringResource(R.plurals.figure_new, new, year.toString()), actions.onStatistics),
    )
    val room = Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Section)
    if (LocalDensity.current.fontScale >= LARGE_TEXT) {
        Column(room, Arrangement.spacedBy(WildlifeSpacing.Small)) { figures.forEach { FigurePanel(it, Modifier.fillMaxWidth()) } }
    } else {
        Row(room.height(IntrinsicSize.Min), Arrangement.spacedBy(WildlifeSpacing.Small)) {
            figures.forEach { FigurePanel(it, Modifier.weight(1f).fillMaxHeight()) }
        }
    }
}

@Composable
private fun FigurePanel(figure: Figure, modifier: Modifier) = Column(
    modifier
        .clip(AlbumShapes.Panel)
        .background(AlbumTheme.colors.surface)
        .clickable(role = Role.Button, onClick = figure.onClick)
        .padding(WildlifeSpacing.Card),
    verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro),
) {
    Text(number(figure.number), style = AlbumTheme.type.cardNumberLarge)
    Text(figure.label, style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft)
}

@Composable
internal fun XpSources(sources: List<Pair<Int, Int>>) = Column {
    SectionHeader(stringResource(R.string.xp_title))
    sources.forEach { (label, xp) ->
        Column(
            Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Small),
            verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card)) {
                Text(stringResource(label), Modifier.weight(1f).alignByBaseline(), style = AlbumTheme.type.body)
                Text(number(xp), Modifier.alignByBaseline(), style = AlbumTheme.type.cardNameTwo)
            }
            ProgressBar(xp.toFloat() / sources.first().second)
            if (label == R.string.xp_regional) {
                val rules = remember { GameRules() }
                val most = rules.regionalDiscovery + rules.regionalRarity.values.max()
                Text(
                    stringResource(R.string.xp_regional_text, number(rules.regionalDiscovery), number(most)),
                    style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft,
                )
            }
        }
    }
}

/** Every award, first the ones the user has. */
@Composable
fun AwardsScreen(state: RecordsUiState, actions: RecordsActions) =
    RecordsPage(stringResource(R.string.awards_title), state, actions, regionKey = null) { records ->
        val columns = rememberSpeciesColumns(3).count
        val (earned, onTheWay) = records.awards.partition(AwardProgress::earned)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
            for ((title, own) in listOf(R.string.awards_earned to earned, R.string.awards_on_the_way to onTheWay)) {
                if (own.isEmpty()) continue
                item(title) { GroupHeader(stringResource(title), own.size.toString()) }
                awardGrid(title.toString(), own, columns, actions)
            }
        }
    }

/** The pages of Essentials and Icons open their region. */
private fun LazyListScope.awardGrid(key: String, awards: List<AwardProgress>, columns: Int, actions: RecordsActions) =
    itemsIndexed(awards.chunked(columns), key = { i, _ -> "$key-$i" }) { i, row ->
        Row(
            Modifier
                .padding(horizontal = WildlifeSpacing.Screen)
                .padding(top = if (i == 0) 0.dp else WildlifeSpacing.Section),
            Arrangement.spacedBy(WildlifeSpacing.Small),
        ) {
            row.forEach { award ->
                val open = award.regionKey?.let {
                    Modifier.clip(AlbumShapes.Panel).clickable(role = Role.Button) { actions.onRegion(it) }
                } ?: Modifier
                AwardBadge(award.award, award.done, award.total, Modifier.weight(1f).then(open), award.detail())
            }
            if (row.size < columns) Spacer(Modifier.weight((columns - row.size).toFloat()))
        }
    }

/** Where or with what. When there is nothing yet, how to begin. */
@Composable
private fun AwardProgress.detail(): String = when (award) {
    Award.Essentials, Award.Icons -> regionName(regionKey.orEmpty())
    Award.TenOfASeries -> series?.text() ?: stringResource(R.string.award_series_rule)
    Award.FourSeasons -> place?.title() ?: stringResource(R.string.award_seasons_rule)
    Award.AllFiveGroups -> stringResource(R.string.award_groups_rule)
    Award.OldFriends -> species?.title() ?: stringResource(R.string.award_old_friends_rule)
}

@Composable
internal fun number(value: Int): String = NumberFormat.getIntegerInstance(appLocale()).format(value)

private const val FIRST_AWARDS = 6
