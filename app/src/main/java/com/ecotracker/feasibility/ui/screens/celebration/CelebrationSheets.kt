package com.wildlife.feasibility.ui.screens.celebration

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.Fact
import com.wildlife.feasibility.ui.album.LARGE_TEXT
import com.wildlife.feasibility.ui.album.Pill
import com.wildlife.feasibility.ui.album.UserPhoto
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.shortText
import com.wildlife.feasibility.ui.screens.collection.text
import com.wildlife.feasibility.ui.screens.profile.number
import com.wildlife.feasibility.ui.screens.records.Thumbnail
import com.wildlife.feasibility.ui.screens.records.grade
import com.wildlife.feasibility.ui.screens.records.styled
import com.wildlife.feasibility.ui.screens.records.title
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

@Composable
internal fun CelebrationUi.Sheet.title(): String = when (this) {
    is CelebrationUi.Update -> news.title()
    is CelebrationUi.Updates -> pluralStringResource(R.plurals.celebration_news_count, news.size, news.size)
}

@Composable
private fun SightingNews.title() =
    stringResource(if (isNew) R.string.celebration_sighting else R.string.celebration_confirmed)

@Composable
internal fun ColumnScope.SheetContent(sheet: CelebrationUi.Sheet, onDone: () -> Unit, onSighting: (uuid: String) -> Unit) {
    when (sheet) {
        is CelebrationUi.Update -> Update(sheet)
        is CelebrationUi.Updates -> Updates(sheet, onSighting)
    }
    WildlifeButton(stringResource(R.string.done), onDone, Modifier.padding(top = WildlifeSpacing.Screen))
    if (sheet is CelebrationUi.Update) {
        WildlifeButton(
            stringResource(R.string.celebration_open_sighting), { onSighting(sheet.news.sighting.uuid) },
            Modifier.padding(top = WildlifeSpacing.Small), secondary = true,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Update(update: CelebrationUi.Update) = Column(verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card)) {
    val sighting = update.news.sighting
    val observation = sighting.observation
    UserPhoto(
        sighting.photoUrl, sighting.group,
        Modifier.fillMaxWidth().aspectRatio(AlbumDimens.PHOTO_RATIO_WIDE).clip(AlbumShapes.Card),
        large = true, silhouette = sighting.card?.silhouette,
    )
    WithXp(update.news.xp) {
        Text(sighting.title(), style = AlbumTheme.type.cardNameLarge.styled(sighting))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card)) {
            sighting.day?.let { Fact(AlbumIcons.Calendar, it.shortText(appLocale())) }
            (sighting.placeName ?: sighting.regionText?.text())?.let { Fact(AlbumIcons.Place, it) }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small), verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small)) {
        val (icon, name, look) = sighting.grade()
        Pill(icon, stringResource(name), look = look)
        if (update.times > 1) Pill(AlbumIcons.Eye, pluralStringResource(R.plurals.times_seen, update.times, update.times))
        // One reason alone is what the title says.
        if (update.xp.size > 1) update.xp.forEach { (reason, xp) -> Pill(xpIcon(reason), stringResource(reason), end = "+${number(xp)}") }
    }
    when {
        !update.news.isNew -> R.string.celebration_confirmed_text
        observation.captive -> R.string.sighting_captive_text
        observation.speciesId == null -> R.string.celebration_unidentified_text
        update.xp.isEmpty() -> R.string.celebration_no_xp_text
        else -> null
    }?.let { Text(stringResource(it), style = AlbumTheme.type.body) }
    update.goal?.let { GoalPanel(it) }
    update.level?.let { LevelPanel(it) }
}

/** What happened, with its XP on the right, or under it with large text. */
@Composable
private fun WithXp(xp: Int, text: @Composable ColumnScope.() -> Unit) {
    val gain: @Composable () -> Unit = {
        if (xp > 0) Text(stringResource(R.string.xp_gain, number(xp)), style = AlbumTheme.type.section, color = AlbumTheme.colors.number)
    }
    if (LocalDensity.current.fontScale >= LARGE_TEXT) {
        Column {
            text()
            gain()
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), content = text)
            gain()
        }
    }
}

@Composable
private fun Updates(updates: CelebrationUi.Updates, onSighting: (uuid: String) -> Unit) {
    updates.news.take(UPDATES_SHOWN).forEach { news ->
        val sighting = news.sighting
        val (icon, _, look) = sighting.grade()
        Row(
            Modifier.fillMaxWidth()
                .clickable(onClickLabel = stringResource(R.string.celebration_open_sighting), role = Role.Button) { onSighting(sighting.uuid) }
                .padding(vertical = 6.dp),
            Arrangement.spacedBy(WildlifeSpacing.Card), Alignment.CenterVertically,
        ) {
            Thumbnail(sighting, 56.dp)
            WithXp(news.xp) {
                Text(sighting.title(), style = AlbumTheme.type.cardName.styled(sighting))
                Row(horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro), verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, null, Modifier.size(AlbumDimens.SmallIcon), tint = look.ink)
                    Text(
                        if (sighting.observation.captive) stringResource(R.string.sighting_captive) else news.title(),
                        style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft,
                    )
                }
            }
        }
    }
    val more = updates.news.size - UPDATES_SHOWN
    if (more > 0) {
        Text(
            pluralStringResource(R.plurals.celebration_more_news, more, more),
            Modifier.padding(vertical = WildlifeSpacing.Small), style = AlbumTheme.type.body,
        )
    }
    HorizontalDivider(Modifier.padding(vertical = WildlifeSpacing.Small), color = AlbumTheme.colors.line)
    Row(Modifier.semantics(mergeDescendants = true) {}) {
        WithXp(updates.news.sumOf(SightingNews::xp)) { Text(stringResource(R.string.xp_total), style = AlbumTheme.type.label) }
    }
    updates.goal?.let { GoalPanel(it, Modifier.padding(top = WildlifeSpacing.Small)) }
    updates.level?.let { LevelPanel(it, Modifier.padding(top = WildlifeSpacing.Small)) }
}

private const val UPDATES_SHOWN = 8
