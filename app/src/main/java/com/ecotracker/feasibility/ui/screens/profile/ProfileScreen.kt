package com.wildlife.feasibility.ui.screens.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.GeneratedProgressionConfig
import com.wildlife.feasibility.R
import com.wildlife.feasibility.game.Progress
import com.wildlife.feasibility.game.steps
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.Carousel
import com.wildlife.feasibility.ui.album.DoorButton
import com.wildlife.feasibility.ui.album.IconCircle
import com.wildlife.feasibility.ui.album.LARGE_TEXT
import com.wildlife.feasibility.ui.album.NumberStrip
import com.wildlife.feasibility.ui.album.ProgressBar
import com.wildlife.feasibility.ui.album.Rank
import com.wildlife.feasibility.ui.album.RankLevel
import com.wildlife.feasibility.ui.album.spoken
import com.wildlife.feasibility.ui.album.title
import com.wildlife.feasibility.ui.album.RankEmblem
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.SpeciesCard
import com.wildlife.feasibility.ui.album.StripNumber
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.album.WildlifeLoading
import com.wildlife.feasibility.ui.album.WildlifeMessage
import com.wildlife.feasibility.ui.album.WildlifeSheet
import com.wildlife.feasibility.ui.album.WildlifeStrip
import com.wildlife.feasibility.ui.album.WildlifeTextField
import com.wildlife.feasibility.ui.album.card
import com.wildlife.feasibility.ui.screens.collection.AlbumBackground
import com.wildlife.feasibility.ui.screens.collection.AlbumEntry
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.screens.collection.text
import com.wildlife.feasibility.ui.screens.records.GoalBar
import com.wildlife.feasibility.ui.screens.records.Records
import com.wildlife.feasibility.ui.screens.records.RecordsActions
import com.wildlife.feasibility.ui.screens.records.RecordsActivity
import com.wildlife.feasibility.ui.screens.records.RecordsUiState
import com.wildlife.feasibility.ui.screens.records.notice
import com.wildlife.feasibility.ui.screens.records.title
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import java.text.NumberFormat

/** The user's card: `docs/style.md` §10.9. */
@Composable
fun ProfileScreen(state: RecordsUiState, actions: RecordsActions, activity: RecordsActivity = RecordsActivity()) = AlbumTheme {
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
                else -> Card(state, state.records, actions, activity)
            }
        }
    }
}

@Composable
private fun Card(state: RecordsUiState, records: Records, actions: RecordsActions, activity: RecordsActivity) {
    val notice = state.notice(activity)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
        if (notice != null) {
            item("notice") {
                WildlifeStrip(
                    notice.icon, notice.text,
                    Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(bottom = WildlifeSpacing.Screen),
                    stringResource(R.string.data_why).takeIf { notice.why }, actions.onData,
                )
            }
        }
        item("rank") { RankCard(state, records, actions) }
        if (state.login == null) {
            item("link") {
                WildlifeButton(
                    stringResource(R.string.begin_link), actions.onLink,
                    Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Section),
                ) { Icon(AlbumIcons.INaturalist, null, tint = AlbumTheme.colors.onButton) }
            }
            item("ranks") {
                SectionHeader(stringResource(R.string.ranks_title))
                Box(Modifier.padding(horizontal = WildlifeSpacing.Screen)) { Ranks(state.rank) }
            }
        }
        if (records.sightings.isEmpty()) return@LazyColumn
        item("doors") { Doors(ageText(state.dataAge(activity.nowMs)), actions) }
        records.goal?.let { goal ->
            item("goal") {
                SectionHeader(stringResource(R.string.goal_title), action = stringResource(R.string.change), onAction = actions.onGoals)
                GoalBar(
                    goal,
                    Modifier.clickable(role = Role.Button) { actions.onGoal(goal) }.padding(bottom = WildlifeSpacing.Card),
                    count = true,
                )
            }
            item("missing") {
                Carousel(
                    goal.missing.take(FEW), AlbumEntry::taxonId, AlbumDimens.CarouselSmall,
                    onAll = { actions.onGoal(goal) }.takeIf { goal.missing.size > FEW },
                ) { entry, modifier ->
                    SpeciesCard(entry.card, { actions.onSpecies(entry.taxonId, entry.card.name, goal.regionKey) }, modifier, oneLine = true)
                }
            }
        }
        item("awards") {
            SectionHeader(stringResource(R.string.awards_title), action = records.awards.starsText(), onAction = actions.onAwards)
            Awards(records.awards, actions)
        }
    }
}

/** To the statistics and to the data, side by side. With large text, one under another. */
@Composable
private fun Doors(age: String, actions: RecordsActions) {
    val statistics: @Composable (Modifier) -> Unit = {
        DoorButton(AlbumIcons.Chart, stringResource(R.string.statistics_title), stringResource(R.string.statistics_detail), actions.onStatistics, it)
    }
    val data: @Composable (Modifier) -> Unit = {
        DoorButton(AlbumIcons.INaturalist, stringResource(R.string.inaturalist), age, actions.onData, it)
    }
    val room = Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Card)
    if (LocalDensity.current.fontScale >= LARGE_TEXT) {
        Column(room, Arrangement.spacedBy(WildlifeSpacing.Small)) {
            statistics(Modifier.fillMaxWidth())
            data(Modifier.fillMaxWidth())
        }
    } else {
        Row(room.height(IntrinsicSize.Min), Arrangement.spacedBy(WildlifeSpacing.Small)) {
            statistics(Modifier.weight(1f).fillMaxHeight())
            data(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

private enum class CardSheet { RANKS, NAME }

/** Who the user is here: the emblem of the rank with the name and the XP next to it, and three numbers. */
@Composable
private fun RankCard(state: RecordsUiState, records: Records, actions: RecordsActions) {
    var sheet by rememberSaveable { mutableStateOf<CardSheet?>(null) }
    Box(Modifier.fillMaxWidth().padding(horizontal = WildlifeSpacing.Screen), Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 560.dp).card()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = stringResource(R.string.ranks_open), role = Role.Button) { sheet = CardSheet.RANKS }
                    .padding(WildlifeSpacing.Screen),
                Arrangement.spacedBy(WildlifeSpacing.Screen), Alignment.CenterVertically,
            ) {
                // The text next to it says the same.
                RankEmblem(
                    state.rank,
                    Modifier.size(if (LocalDensity.current.fontScale >= LARGE_TEXT) 88.dp else 120.dp).clearAndSetSemantics {},
                )
                Column(Modifier.weight(1f)) {
                    if (state.name != null) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable(onClickLabel = stringResource(R.string.name_open), role = Role.Button) { sheet = CardSheet.NAME }
                                .heightIn(min = AlbumDimens.Target),
                            Arrangement.spacedBy(WildlifeSpacing.Small), Alignment.CenterVertically,
                        ) {
                            Text(
                                state.name, Modifier.weight(1f, fill = false).semantics { heading() }, style = AlbumTheme.type.memoryTitle,
                                maxLines = 2, overflow = TextOverflow.Ellipsis,
                            )
                            Icon(AlbumIcons.Edit, null, Modifier.size(AlbumDimens.SmallIcon), tint = AlbumTheme.colors.inkSoft)
                        }
                    }
                    Row(Modifier.padding(bottom = WildlifeSpacing.Small), verticalAlignment = Alignment.CenterVertically) {
                        val alone = state.name == null
                        val spoken = state.rank.spoken()
                        Text(
                            state.rank.title(), Modifier.weight(1f, fill = false).semantics { contentDescription = spoken },
                            style = if (alone) AlbumTheme.type.memoryTitle else AlbumTheme.type.cardNameTwo,
                            color = if (alone) AlbumTheme.colors.ink else AlbumTheme.colors.number,
                        )
                        Icon(AlbumIcons.Next, null, Modifier.size(AlbumDimens.SmallIcon), tint = AlbumTheme.colors.number)
                    }
                    val progress = state.progress
                    if (progress == null || records.sightings.isEmpty()) {
                        Text(stringResource(R.string.profile_begin), style = AlbumTheme.type.small)
                    } else Experience(progress, state.rankProgress)
                }
            }
            if (records.sightings.isNotEmpty()) {
                val year = state.today.year
                val new = records.newIn(year)
                NumberStrip(
                    listOf(
                        StripNumber(
                            AlbumIcons.Paw, records.speciesCount,
                            pluralStringResource(R.plurals.figure_species, records.speciesCount), actions.onStatistics,
                        ),
                        StripNumber(
                            AlbumIcons.Globe, records.countries,
                            pluralStringResource(R.plurals.figure_countries, records.countries), actions.onPlaces,
                        ),
                        StripNumber(
                            AlbumIcons.Album, new, pluralStringResource(R.plurals.figure_new, new, year.toString()), actions.onStatistics,
                        ),
                    ),
                )
            }
        }
    }
    when (sheet) {
        null -> Unit
        CardSheet.RANKS -> WildlifeSheet(stringResource(R.string.ranks_title), { sheet = null }) { Ranks(state.rank) }
        CardSheet.NAME -> WildlifeSheet(stringResource(R.string.name_title), { sheet = null }, opensFully = true) {
            NameForm(state.name.orEmpty(), state.login.orEmpty()) {
                sheet = null
                actions.onName(it)
            }
        }
    }
}

/** The XP so far, and the level it leads to. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Experience(progress: Progress, fraction: Float) {
    val xp = stringResource(R.string.xp, number(progress.xp))
    val next = progress.nextStep?.let(RankLevel::of)
    if (next == null) {
        Text(xp, style = AlbumTheme.type.label)
        return
    }
    val left = stringResource(R.string.xp_to_next, number(progress.xpToNextStep ?: 0), next.spoken().lowercase(appLocale()))
    Column(
        Modifier.clearAndSetSemantics { contentDescription = "$xp. $left" },
        Arrangement.spacedBy(WildlifeSpacing.Micro),
    ) {
        ProgressBar(fraction)
        FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text(xp, Modifier.padding(end = WildlifeSpacing.Small), style = AlbumTheme.type.small)
            Text(next.title(), style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft)
        }
    }
}

/**
 * Every rank and where it begins, the ones still to come in grey. The current one has the XP of its level, and
 * the ones before it have the frame of their last one.
 */
@Composable
internal fun Ranks(current: RankLevel) = Column(verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small)) {
    val colors = AlbumTheme.colors
    Text(stringResource(R.string.ranks_levels), Modifier.padding(bottom = WildlifeSpacing.Micro), style = AlbumTheme.type.body)
    val steps = GeneratedProgressionConfig.levels.steps().groupBy { Rank.of(it.level.key) }
    steps.forEach { (rank, levels) ->
        val reached = rank <= current.rank
        val isCurrent = rank == current.rank
        Row(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
            Arrangement.spacedBy(WildlifeSpacing.Card), Alignment.CenterVertically,
        ) {
            RankEmblem(
                if (isCurrent) current else RankLevel(rank, if (reached) rank.levels else 1),
                Modifier.size(56.dp).clearAndSetSemantics {}, reached = reached,
            )
            Column(Modifier.weight(1f)) {
                val spoken = if (isCurrent) current.spoken() else stringResource(rank.title)
                Text(
                    if (isCurrent) current.title() else stringResource(rank.title), Modifier.semantics { contentDescription = spoken },
                    style = if (isCurrent) AlbumTheme.type.label else AlbumTheme.type.body,
                    color = if (reached) colors.ink else colors.inkSoft,
                )
                Text(
                    stringResource(R.string.xp, number(levels[if (isCurrent) current.level - 1 else 0].thresholdXp)), style = AlbumTheme.type.small, color = colors.inkSoft,
                )
            }
            if (isCurrent) Text(stringResource(R.string.rank_now), style = AlbumTheme.type.small)
            if (reached) Icon(AlbumIcons.Check, null)
        }
    }
}

/** What the user wants to be called. It never leaves the phone. */
@Composable
internal fun NameForm(name: String, login: String, onName: (String) -> Unit) = Column {
    var text by rememberSaveable { mutableStateOf(name) }
    Text(
        stringResource(R.string.name_text, login), Modifier.padding(bottom = WildlifeSpacing.Card), style = AlbumTheme.type.body,
    )
    WildlifeTextField(
        text, { text = it.take(LONGEST_NAME) }, stringResource(R.string.name_title), hint = login, onAction = { onName(text) },
    )
    WildlifeButton(stringResource(R.string.name_save), { onName(text) }, Modifier.padding(top = WildlifeSpacing.Screen))
}

@Composable
internal fun number(value: Int): String = NumberFormat.getIntegerInstance(appLocale()).format(value)

/** How many cards of a longer list. */
internal const val FEW = 6
private const val LONGEST_NAME = 40
