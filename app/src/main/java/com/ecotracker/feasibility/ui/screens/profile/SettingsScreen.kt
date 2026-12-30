package com.wildlife.feasibility.ui.screens.profile

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.LocalDataInventory
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ThemeChoice
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.ChoiceRow
import com.wildlife.feasibility.ui.album.ListRow
import com.wildlife.feasibility.ui.album.RegionPoster
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.TextLink
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.album.WildlifeSheet
import com.wildlife.feasibility.ui.album.WildlifeTextField
import com.wildlife.feasibility.ui.screens.celebration.CelebrationTrial
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.screens.records.PlainPage
import com.wildlife.feasibility.ui.screens.records.RecordsActions
import com.wildlife.feasibility.ui.screens.records.RecordsUiState
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumMotion
import com.wildlife.feasibility.ui.theme.AlbumRegions
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.LocalAppRegion
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** What can be changed in Settings and on the iNaturalist page. */
data class SettingsActions(
    val onTheme: (ThemeChoice) -> Unit = {},
    /** Null to follow the phone. */
    val onLanguage: (String?) -> Unit = {},
    /** Whether the home begins with the map of the regions, or else with an animal. */
    val onHomeMap: (Boolean) -> Unit = {},
    /** Opens the phone's own settings of this app. */
    val onPermissions: () -> Unit = {},
    val onFreeImages: () -> Unit = {},
    val onCredits: () -> Unit = {},
    val onCopyReport: () -> Unit = {},
    /** Null outside debug builds. */
    val onTryCelebration: ((CelebrationTrial) -> Unit)? = null,
    /** Next to the celebrations: the map with regions whose lists are complete. */
    val onTryRegions: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onPublicProfile: () -> Unit = {},
    val onUnlink: () -> Unit = {},
)

private enum class Sheet { LANGUAGE, HOME, IMAGES, TRIALS, DELETE }

/** `docs/style.md` §10.18. It also works when the stored data cannot be read, to delete it. */
@Composable
fun SettingsScreen(
    state: RecordsUiState,
    theme: ThemeChoice,
    language: String?,
    homeMap: Boolean,
    localData: LocalDataInventory?,
    locationAllowed: Boolean,
    actions: RecordsActions,
    settings: SettingsActions,
    nowMs: Long = System.currentTimeMillis(),
) = PlainPage(stringResource(R.string.settings_title), actions.onBack) {
    var sheet by rememberSaveable { mutableStateOf<Sheet?>(null) }
    val images = localData?.imageCacheBytes ?: 0
    LazyColumn(contentPadding = pageEnd()) {
        item("look") {
            SectionHeader(stringResource(R.string.settings_look))
            ThemePicker(theme, settings.onTheme)
            ListRow(stringResource(R.string.settings_language), languageName(language), icon = AlbumIcons.Globe) { sheet = Sheet.LANGUAGE }
            ListRow(stringResource(R.string.settings_home), homeTop(homeMap), icon = AlbumIcons.Home) { sheet = Sheet.HOME }
        }
        item("data") {
            SectionHeader(stringResource(R.string.settings_data))
            if (state.records != null) {
                ListRow(
                    stringResource(R.string.inaturalist),
                    if (state.login == null) stringResource(R.string.settings_no_account) else "${state.login} · ${ageText(state.dataAge(nowMs))}",
                    icon = AlbumIcons.INaturalist, onClick = if (state.login == null) actions.onLink else actions.onData,
                )
            }
            ListRow(
                stringResource(R.string.settings_location),
                stringResource(if (locationAllowed) R.string.settings_allowed else R.string.settings_not_allowed),
                icon = AlbumIcons.Place, note = stringResource(R.string.settings_location_note), onClick = settings.onPermissions,
            )
            ListRow(
                stringResource(R.string.settings_images),
                localData?.let { stringResource(R.string.settings_megabytes, megabytes(images), megabytes(it.imageCacheCapacityBytes)) }.orEmpty(),
                icon = AlbumIcons.Photos, onClick = { sheet = Sheet.IMAGES }.takeIf { images > 0 },
            )
        }
        item("app") {
            SectionHeader(stringResource(R.string.settings_app))
            ListRow(stringResource(R.string.credits_title), icon = AlbumIcons.Notebook, onClick = settings.onCredits)
            ListRow(stringResource(R.string.settings_version), localData?.appVersionName.orEmpty(), icon = AlbumIcons.Paw)
            Report(settings.onCopyReport, settings.onTryCelebration?.let { { sheet = Sheet.TRIALS } })
        }
        item("delete") {
            ListRow(
                stringResource(R.string.settings_delete), modifier = Modifier.padding(top = WildlifeSpacing.Section),
                icon = AlbumIcons.Bin, danger = true,
            ) { sheet = Sheet.DELETE }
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
        Sheet.HOME -> WildlifeSheet(stringResource(R.string.settings_home), { sheet = null }) {
            listOf(true, false).forEach { map ->
                ChoiceRow(homeTop(map), map == homeMap, {
                    sheet = null
                    settings.onHomeMap(map)
                })
            }
        }
        Sheet.IMAGES -> WildlifeSheet(stringResource(R.string.images_question, megabytes(images)), { sheet = null }) {
            Confirmation(R.string.images_text, R.string.images_keep, R.string.images_free, { sheet = null }) {
                sheet = null
                settings.onFreeImages()
            }
        }
        Sheet.TRIALS -> WildlifeSheet(stringResource(R.string.settings_try_celebrations), { sheet = null }, opensFully = true) {
            Text(stringResource(R.string.trial_text), style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft)
            ChoiceRow(stringResource(R.string.trial_regions), selected = false, {
                sheet = null
                settings.onTryRegions()
            })
            CelebrationTrial.entries.forEach { trial ->
                ChoiceRow(stringResource(trial.title), selected = false, {
                    sheet = null
                    settings.onTryCelebration?.invoke(trial)
                })
            }
        }
        Sheet.DELETE -> WildlifeSheet(stringResource(R.string.delete_question), { sheet = null }, opensFully = true) {
            DeleteForm({ sheet = null }) {
                sheet = null
                settings.onDelete()
            }
        }
    }
}

/** The three looks, each as a small page with the landscape of the region. */
@Composable
private fun ThemePicker(chosen: ThemeChoice, onChoose: (ThemeChoice) -> Unit) = Row(
    Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(bottom = WildlifeSpacing.Small).widthIn(max = 440.dp).selectableGroup(),
    Arrangement.spacedBy(WildlifeSpacing.Small),
) {
    val colors = AlbumTheme.colors
    ThemeChoice.entries.forEach { choice ->
        val selected = choice == chosen
        val edge by animateColorAsState(if (selected) colors.button else Color.Transparent, tween(AlbumMotion.SWITCH_MS), label = "edge")
        Column(
            Modifier.weight(1f).clip(AlbumShapes.Card).selectable(selected, role = Role.RadioButton) { onChoose(choice) }
                .padding(bottom = WildlifeSpacing.Small),
            Arrangement.spacedBy(WildlifeSpacing.Small), Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().aspectRatio(0.8f).border(AlbumDimens.FrameMark, edge, AlbumShapes.Card).padding(6.dp)) {
                Box(Modifier.fillMaxSize().clip(AlbumShapes.Photo)) {
                    if (choice != ThemeChoice.DARK) SmallPage(dark = false)
                    if (choice != ThemeChoice.LIGHT) SmallPage(dark = true, Modifier.clip(if (choice == ThemeChoice.SYSTEM) LowerHalf else RectangleShape))
                }
                if (selected) {
                    Icon(
                        AlbumIcons.Check, null,
                        Modifier.align(Alignment.BottomEnd).background(colors.button, CircleShape).padding(WildlifeSpacing.Micro).size(AlbumDimens.SmallIcon),
                        tint = colors.onButton,
                    )
                }
            }
            Text(
                stringResource(
                    when (choice) {
                        ThemeChoice.SYSTEM -> R.string.language_system
                        ThemeChoice.LIGHT -> R.string.theme_light
                        ThemeChoice.DARK -> R.string.theme_dark
                    },
                ),
                style = if (selected) AlbumTheme.type.label else AlbumTheme.type.body, textAlign = TextAlign.Center,
            )
        }
    }
}

/** The colours of the app in one theme: a landscape, two cards and the bar. */
@Composable
private fun SmallPage(dark: Boolean, modifier: Modifier = Modifier) = AlbumTheme(dark = dark) {
    val colors = AlbumTheme.colors
    Column(modifier.fillMaxSize().background(colors.page)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            RegionPoster(LocalAppRegion.current ?: AlbumRegions.MEDITERRANEAN, layers = 6, decorative = true)
        }
        Row(Modifier.padding(WildlifeSpacing.Small), Arrangement.spacedBy(WildlifeSpacing.Micro)) {
            repeat(2) { Spacer(Modifier.weight(1f).height(20.dp).background(colors.card, AlbumShapes.Photo)) }
        }
        Spacer(Modifier.fillMaxWidth().height(10.dp).background(colors.nav))
    }
}

private val LowerHalf = GenericShape { size, _ ->
    moveTo(size.width, 0f)
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
}

/** Apart from the rest and without its colours, because it is not for who uses the app. */
@Composable
private fun Report(onCopy: () -> Unit, onTry: (() -> Unit)?) = Column(
    Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Section).fillMaxWidth()
        .background(AlbumTheme.colors.casual.fill, AlbumShapes.Card).padding(WildlifeSpacing.Card),
) {
    val soft = AlbumTheme.colors.casual.ink
    Row(horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small), verticalAlignment = Alignment.CenterVertically) {
        Icon(AlbumIcons.Code, null, Modifier.size(AlbumDimens.SmallIcon), tint = soft)
        Text(stringResource(R.string.report_title), Modifier.semantics { heading() }, style = AlbumTheme.type.label, color = soft)
    }
    Text(stringResource(R.string.report_text), Modifier.padding(top = WildlifeSpacing.Micro), style = AlbumTheme.type.small, color = soft)
    // The space inside the link lines it up with the text.
    TextLink(stringResource(R.string.settings_copy_report), onCopy, Modifier.offset(x = -WildlifeSpacing.Small))
    if (onTry != null) TextLink(stringResource(R.string.settings_try_celebrations), onTry, Modifier.offset(x = -WildlifeSpacing.Small))
}

/** What is lost and what is not. Nothing is deleted until a word is typed. */
@Composable
internal fun DeleteForm(onKeep: () -> Unit, onDelete: () -> Unit) = Column {
    var typed by rememberSaveable { mutableStateOf("") }
    val word = stringResource(R.string.delete_word)
    val sure = typed.trim().equals(word, ignoreCase = true)
    val colors = AlbumTheme.colors
    Column(
        Modifier.fillMaxWidth().background(colors.problem.fill, AlbumShapes.Card).padding(WildlifeSpacing.Card),
        Arrangement.spacedBy(WildlifeSpacing.Small),
    ) {
        Text(stringResource(R.string.delete_forever), style = AlbumTheme.type.cardNameTwo, color = colors.problem.ink)
        for (lost in listOf(R.string.delete_account, R.string.delete_game, R.string.delete_images)) {
            Line(AlbumIcons.Close, stringResource(lost), colors.problem.ink)
        }
    }
    Column(Modifier.padding(WildlifeSpacing.Card)) { Line(AlbumIcons.Check, stringResource(R.string.delete_kept), colors.confirmed.ink) }
    Text(stringResource(R.string.delete_type, word), Modifier.padding(vertical = WildlifeSpacing.Small), style = AlbumTheme.type.label)
    WildlifeTextField(typed, { typed = it }, stringResource(R.string.delete_type, word))
    WildlifeButton(
        stringResource(R.string.delete_all), onDelete, Modifier.padding(top = WildlifeSpacing.Screen), danger = true, enabled = sure,
    )
    WildlifeButton(stringResource(R.string.delete_keep), onKeep, Modifier.padding(top = WildlifeSpacing.Small), secondary = true)
}

@Composable
private fun Line(icon: ImageVector, text: String, color: Color) = Row(horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small)) {
    Icon(icon, null, Modifier.size(AlbumDimens.SmallIcon), tint = color)
    Text(text, style = AlbumTheme.type.body, color = color)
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
private fun homeTop(map: Boolean) = stringResource(if (map) R.string.animals_map else R.string.settings_home_species)

@Composable
private fun megabytes(bytes: Long): String = number((bytes / (1024 * 1024)).toInt())

private val LANGUAGES = listOf(null, "ca", "en")
