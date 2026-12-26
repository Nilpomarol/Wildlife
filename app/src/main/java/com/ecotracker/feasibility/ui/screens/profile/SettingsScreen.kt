package com.wildlife.feasibility.ui.screens.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.LocalDataInventory
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ThemeChoice
import com.wildlife.feasibility.ui.album.ChoiceRow
import com.wildlife.feasibility.ui.album.ListRow
import com.wildlife.feasibility.ui.album.Rank
import com.wildlife.feasibility.ui.album.RankEmblem
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.SegmentedTabs
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.album.WildlifeSheet
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.screens.records.PlainPage
import com.wildlife.feasibility.ui.screens.records.RecordsActions
import com.wildlife.feasibility.ui.screens.records.RecordsUiState
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** What can be changed here and on the account page. */
data class SettingsActions(
    val onTheme: (ThemeChoice) -> Unit = {},
    /** Null to follow the phone. */
    val onLanguage: (String?) -> Unit = {},
    val onTitle: (Rank) -> Unit = {},
    val onCopyReport: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onPublicProfile: () -> Unit = {},
    val onUnlink: () -> Unit = {},
)

private enum class Sheet { LANGUAGE, TITLE, DELETE }

/** `docs/style.md` §10.18. It also works when the stored data cannot be read, to delete it. */
@Composable
fun SettingsScreen(
    state: RecordsUiState,
    theme: ThemeChoice,
    language: String?,
    localData: LocalDataInventory?,
    actions: RecordsActions,
    settings: SettingsActions,
    nowMs: Long = System.currentTimeMillis(),
) = PlainPage(stringResource(R.string.settings_title), actions.onBack) {
    var sheet by rememberSaveable { mutableStateOf<Sheet?>(null) }
    val records = state.records
    LazyColumn(contentPadding = pageEnd()) {
        item("look") {
            SectionHeader(stringResource(R.string.settings_look))
            SegmentedTabs(
                listOf(R.string.theme_system, R.string.theme_light, R.string.theme_dark).map { stringResource(it) },
                theme.ordinal, { settings.onTheme(ThemeChoice.entries[it]) },
                Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(bottom = WildlifeSpacing.Small),
            )
            ListRow(stringResource(R.string.settings_language), languageName(language)) { sheet = Sheet.LANGUAGE }
            if (state.login != null) {
                ListRow(stringResource(R.string.settings_worn_title), stringResource(state.title.title)) { sheet = Sheet.TITLE }
            }
        }
        if (records != null) item("inaturalist") {
            SectionHeader(stringResource(R.string.inaturalist))
            if (state.login == null) {
                ListRow(stringResource(R.string.settings_account), stringResource(R.string.settings_no_account), onClick = actions.onLink)
            } else {
                ListRow(stringResource(R.string.settings_account), state.login, onClick = actions.onAccount)
                ListRow(stringResource(R.string.settings_updates), ageText(state.dataAge(nowMs)), onClick = actions.onData)
                ListRow(
                    stringResource(R.string.outing_not_in_album), number(records.unidentified.size + records.captive.size),
                    onClick = actions.onNotInAlbum,
                )
                ListRow(
                    stringResource(R.string.not_on_map_title),
                    number(records.hidden.size + records.private.size + records.approximate.size), onClick = actions.onNotOnMap,
                )
            }
        }
        item("phone") {
            SectionHeader(stringResource(R.string.settings_phone))
            ListRow(
                stringResource(R.string.settings_images),
                localData?.let { stringResource(R.string.settings_megabytes, megabytes(it.imageCacheBytes), megabytes(it.imageCacheCapacityBytes)) }.orEmpty(),
            )
            ListRow(stringResource(R.string.settings_copy_report), onClick = settings.onCopyReport)
            ListRow(stringResource(R.string.settings_delete)) { sheet = Sheet.DELETE }
            Note(R.string.settings_report_text)
        }
        item("app") {
            SectionHeader(stringResource(R.string.settings_app))
            ListRow(stringResource(R.string.settings_version), localData?.appVersionName.orEmpty())
        }
    }
    when (sheet) {
        null -> Unit
        Sheet.LANGUAGE -> WildlifeSheet(stringResource(R.string.settings_language), { sheet = null }) {
            LANGUAGES.forEach { tag ->
                ChoiceRow(languageName(tag), tag == language, {
                    sheet = null
                    settings.onLanguage(tag)
                })
            }
        }
        Sheet.TITLE -> WildlifeSheet(stringResource(R.string.settings_choose_title), { sheet = null }) {
            TitleChoices(state.rank, state.title) {
                sheet = null
                settings.onTitle(it)
            }
        }
        Sheet.DELETE -> WildlifeSheet(stringResource(R.string.delete_question), { sheet = null }) {
            Confirmation(R.string.delete_text, R.string.delete_keep, R.string.delete_all, { sheet = null }) {
                sheet = null
                settings.onDelete()
            }
        }
    }
}

/** The account that the album follows: `docs/ui_architecture.md` §7. */
@Composable
fun AccountScreen(
    state: RecordsUiState,
    actions: RecordsActions,
    settings: SettingsActions,
    nowMs: Long = System.currentTimeMillis(),
) = PlainPage(state.login.orEmpty(), actions.onBack) {
    var asking by rememberSaveable { mutableStateOf(false) }
    LazyColumn(contentPadding = pageEnd()) {
        item {
            Text(
                stringResource(R.string.account_text),
                Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(bottom = WildlifeSpacing.Card),
                style = AlbumTheme.type.lead,
            )
            ListRow(stringResource(R.string.account_public_profile), onClick = settings.onPublicProfile)
            ListRow(stringResource(R.string.data_title), ageText(state.dataAge(nowMs)), onClick = actions.onData)
            WildlifeButton(
                stringResource(R.string.account_unlink), { asking = true },
                Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Section), secondary = true,
            )
        }
    }
    if (asking) WildlifeSheet(stringResource(R.string.unlink_question, state.login.orEmpty()), { asking = false }) {
        Confirmation(R.string.unlink_text, R.string.unlink_keep, R.string.unlink, { asking = false }) {
            asking = false
            settings.onUnlink()
        }
    }
}

/** The ranks already reached, the latest first. */
@Composable
internal fun TitleChoices(reached: Rank, worn: Rank, onChoose: (Rank) -> Unit) = Column {
    Text(
        stringResource(R.string.settings_choose_title_text), Modifier.padding(bottom = WildlifeSpacing.Small),
        style = AlbumTheme.type.body,
    )
    Rank.entries.filter { it <= reached }.reversed().forEach { rank ->
        ChoiceRow(stringResource(rank.title), rank == worn, { onChoose(rank) }) { RankEmblem(rank, Modifier.size(44.dp)) }
    }
}

/** What disappears and what does not. The filled button leaves everything as it is: §10.18. */
@Composable
internal fun Confirmation(text: Int, keep: Int, act: Int, onKeep: () -> Unit, onAct: () -> Unit) = Column {
    Text(stringResource(text), Modifier.padding(bottom = WildlifeSpacing.Section), style = AlbumTheme.type.body)
    WildlifeButton(stringResource(keep), onKeep)
    WildlifeButton(stringResource(act), onAct, Modifier.padding(top = WildlifeSpacing.Small), secondary = true)
}

@Composable
internal fun Note(text: Int) = Text(
    stringResource(text), Modifier.padding(PaddingValues(WildlifeSpacing.Screen, WildlifeSpacing.Card)),
    style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft,
)

/** Each language has its own name in every language. */
@Composable
private fun languageName(tag: String?): String = stringResource(
    when (tag) {
        "ca" -> R.string.language_catalan
        "en" -> R.string.language_english
        else -> R.string.language_system
    },
)

@Composable
private fun megabytes(bytes: Long): String = number((bytes / (1024 * 1024)).toInt())

private val LANGUAGES = listOf(null, "ca", "en")
