package com.wildlife.feasibility.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.screens.records.RecordsActions
import com.wildlife.feasibility.ui.screens.records.RecordsActivity
import com.wildlife.feasibility.ui.screens.records.RecordsPage
import com.wildlife.feasibility.ui.screens.records.RecordsUiState
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** The one place that explains how recent the data is: `docs/style.md` §10.14. */
@Composable
fun DataScreen(state: RecordsUiState, activity: RecordsActivity, actions: RecordsActions) =
    RecordsPage(stringResource(R.string.data_title), state, actions, regionKey = null) { records ->
        LazyColumn(contentPadding = pageEnd()) {
            item("state") {
                Freshness(state, activity)
                if (!activity.syncing) {
                    val upToDate = !activity.syncFailed && state.dataAge(activity.nowMs) == 0
                    WildlifeButton(
                        stringResource(if (activity.syncFailed) R.string.retry else R.string.update_now), actions.onSync,
                        Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Card),
                        secondary = upToDate,
                    )
                }
            }
            item("counts") {
                SectionHeader(
                    state.login.orEmpty(), action = stringResource(R.string.settings_account), onAction = actions.onAccount,
                )
                for ((name, count) in listOf(
                    R.string.data_public to records.sightings.size,
                    R.string.data_confirmed to records.sightings.count { it.confirmed },
                    R.string.data_waiting to records.sightings.count { it.observation.qualityGrade == "needs_id" },
                )) {
                    ListRow(stringResource(name), number(count), detailStyle = AlbumTheme.type.cardNameTwo)
                }
                ListRow(
                    stringResource(R.string.outing_not_in_album), number(records.unidentified.size + records.captive.size),
                    detailStyle = AlbumTheme.type.cardNameTwo, onClick = actions.onNotInAlbum,
                )
                Note(R.string.data_text)
            }
        }
    }

/** The state in words, read aloud when it changes. */
@Composable
private fun Freshness(state: RecordsUiState, activity: RecordsActivity) {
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
    Row(
        Modifier
            .padding(horizontal = WildlifeSpacing.Screen)
            .padding(top = WildlifeSpacing.Small)
            .fillMaxWidth()
            .background(AlbumTheme.colors.surface, AlbumShapes.Panel)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            .padding(WildlifeSpacing.Screen),
        Arrangement.spacedBy(WildlifeSpacing.Card),
    ) {
        Icon(icon, null)
        Column(verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro)) {
            Text(title, Modifier.semantics { heading() }, style = AlbumTheme.type.cardNameTwo)
            Text(text, style = AlbumTheme.type.body, color = AlbumTheme.colors.inkSoft)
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
