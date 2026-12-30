package com.wildlife.feasibility.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.ListRow
import com.wildlife.feasibility.ui.album.NumberStrip
import com.wildlife.feasibility.ui.album.StripNumber
import com.wildlife.feasibility.ui.album.TextLink
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.album.WildlifeSheet
import com.wildlife.feasibility.ui.album.card
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.screens.records.PlainPage
import com.wildlife.feasibility.ui.screens.records.Records
import com.wildlife.feasibility.ui.screens.records.RecordsActions
import com.wildlife.feasibility.ui.screens.records.RecordsActivity
import com.wildlife.feasibility.ui.screens.records.RecordsUiState
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.INaturalistGreen
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** The account and how recent its data is: `docs/style.md` §10.14. */
@Composable
fun DataScreen(state: RecordsUiState, activity: RecordsActivity, actions: RecordsActions, settings: SettingsActions) =
    PlainPage(stringResource(R.string.inaturalist), actions.onBack) {
        var asking by rememberSaveable { mutableStateOf(false) }
        val login = state.login.orEmpty()
        LazyColumn(contentPadding = pageEnd()) {
            item("account") { Account(login, state.records, actions, settings) }
            item("state") { Freshness(state, activity, actions.onSync) }
            state.records?.let { records ->
                item("elsewhere") {
                    val lists = listOf(
                        Triple(R.string.outing_not_in_album, AlbumIcons.Album, records.unidentified.size + records.captive.size) to actions.onNotInAlbum,
                        Triple(R.string.not_on_map_title, AlbumIcons.Place, records.hidden.size + records.private.size + records.approximate.size) to actions.onNotOnMap,
                    )
                    Column(Modifier.padding(top = WildlifeSpacing.Card)) {
                        for ((list, open) in lists) {
                            val (name, icon, count) = list
                            if (count > 0) ListRow(stringResource(name), number(count), detailStyle = AlbumTheme.type.cardNameTwo, icon = icon, onClick = open)
                        }
                    }
                }
            }
            item("end") {
                Note(R.string.data_text)
                Box(Modifier.fillMaxWidth().padding(top = WildlifeSpacing.Screen), Alignment.Center) {
                    TextLink(stringResource(R.string.account_unlink), { asking = true })
                }
            }
        }
        if (asking) WildlifeSheet(stringResource(R.string.unlink_question, login), { asking = false }) {
            Confirmation(R.string.unlink_text, R.string.unlink_keep, R.string.unlink, { asking = false }) {
                asking = false
                settings.onUnlink()
            }
        }
    }

/** Whose observations these are, with its public page and three numbers. */
@Composable
private fun Account(login: String, records: Records?, actions: RecordsActions, settings: SettingsActions) =
    Column(Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Small).card()) {
        Column(Modifier.padding(WildlifeSpacing.Screen), Arrangement.spacedBy(WildlifeSpacing.Card)) {
            Column {
                Text(login, Modifier.semantics { heading() }, style = AlbumTheme.type.section)
                Text(stringResource(R.string.account_text), style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft)
            }
            WildlifeButton(stringResource(R.string.account_public_profile), settings.onPublicProfile, secondary = true) {
                Icon(AlbumIcons.INaturalist, null, tint = INaturalistGreen)
            }
        }
        if (records != null) {
            NumberStrip(
                listOf(
                    StripNumber(AlbumIcons.Photos, records.sightings.size, stringResource(R.string.data_public)),
                    StripNumber(AlbumIcons.Seal, records.sightings.count { it.confirmed }, stringResource(R.string.data_confirmed)),
                    StripNumber(
                        AlbumIcons.Question, records.waiting.size, stringResource(R.string.data_waiting), actions.onWaiting.takeIf { records.waiting.isNotEmpty() },
                    ),
                ),
            )
        }
    }

/** The state in words, read aloud when it changes, with its colour and its button. */
@Composable
private fun Freshness(state: RecordsUiState, activity: RecordsActivity, onSync: () -> Unit) {
    val colors = AlbumTheme.colors
    val age = state.dataAge(activity.nowMs)
    val last = if (state.syncedAtMs == null) stringResource(R.string.data_never)
    else stringResource(R.string.data_last, momentText(state.syncedAtMs))
    val (icon, title, text) = when {
        activity.syncing -> Triple(AlbumIcons.Clock, stringResource(R.string.updating), stringResource(R.string.updating_text))
        activity.syncFailed -> Triple(
            AlbumIcons.Offline, stringResource(R.string.data_failed),
            if (age == null) last else stringResource(R.string.data_failed_text, last),
        )
        age == null -> Triple(AlbumIcons.Clock, stringResource(R.string.data_none), last)
        age == 0 -> Triple(AlbumIcons.Check, stringResource(R.string.data_up_to_date), last)
        else -> Triple(AlbumIcons.Clock, pluralStringResource(R.plurals.data_age, age, age), last)
    }
    val look = when {
        activity.syncing -> colors.casual
        activity.syncFailed -> colors.problem
        age == 0 -> colors.confirmed
        else -> colors.waiting
    }
    Column(
        Modifier
            .padding(horizontal = WildlifeSpacing.Screen)
            .padding(top = WildlifeSpacing.Card)
            .fillMaxWidth()
            .background(look.fill, AlbumShapes.Card)
            .padding(WildlifeSpacing.Screen),
        Arrangement.spacedBy(WildlifeSpacing.Card),
    ) {
        Row(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            Arrangement.spacedBy(WildlifeSpacing.Card), Alignment.CenterVertically,
        ) {
            Box(Modifier.size(AlbumDimens.Target).background(look.ink, CircleShape), Alignment.Center) { Icon(icon, null, tint = look.fill) }
            Column(verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro)) {
                Text(title, Modifier.semantics { heading() }, style = AlbumTheme.type.cardNameTwo, color = look.ink)
                Text(text, style = AlbumTheme.type.small, color = look.ink)
            }
        }
        if (!activity.syncing) {
            WildlifeButton(
                stringResource(if (activity.syncFailed) R.string.retry else R.string.update_now), onSync,
                secondary = !activity.syncFailed && age == 0,
            )
        }
    }
}

/** How recent the data is, in the few words that fit in a row. */
@Composable
internal fun ageText(age: Int?): String = when (age) {
    null -> stringResource(R.string.data_age_none)
    0 -> stringResource(R.string.data_age_today)
    else -> pluralStringResource(R.plurals.data_age_short, age, age)
}

@Composable
private fun momentText(atMs: Long): String = Instant.ofEpochMilli(atMs).atZone(ZoneId.systemDefault())
    .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.LONG, FormatStyle.SHORT).withLocale(appLocale()))
