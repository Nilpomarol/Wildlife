package com.wildlife.feasibility.ui.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.wildlife.feasibility.LocalDataInventory
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ThemeChoice
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.PlaceName
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.testObservation
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.ui.album.AWARD_STARS
import com.wildlife.feasibility.ui.album.Award
import com.wildlife.feasibility.ui.album.Rank
import com.wildlife.feasibility.ui.album.RankLevel
import com.wildlife.feasibility.ui.album.WildlifeSheetContent
import com.wildlife.feasibility.ui.screens.celebration.CelebrationTrial
import com.wildlife.feasibility.ui.screens.collection.AlbumBackground
import com.wildlife.feasibility.ui.screens.nearby.NearbyResults
import com.wildlife.feasibility.ui.screens.nearby.Reported
import com.wildlife.feasibility.ui.screens.profile.AwardExplained
import com.wildlife.feasibility.ui.screens.profile.AwardsScreen
import com.wildlife.feasibility.ui.screens.profile.Confirmation
import com.wildlife.feasibility.ui.screens.profile.CreditsScreen
import com.wildlife.feasibility.ui.screens.profile.DataScreen
import com.wildlife.feasibility.ui.screens.profile.DeleteForm
import com.wildlife.feasibility.ui.screens.profile.GoalsScreen
import com.wildlife.feasibility.ui.screens.profile.NameForm
import com.wildlife.feasibility.ui.screens.profile.ProfileScreen
import com.wildlife.feasibility.ui.screens.profile.Ranks
import com.wildlife.feasibility.ui.screens.profile.SeenOnceScreen
import com.wildlife.feasibility.ui.screens.profile.SettingsActions
import com.wildlife.feasibility.ui.screens.profile.SettingsScreen
import com.wildlife.feasibility.ui.screens.profile.StatisticsScreen
import com.wildlife.feasibility.ui.screens.records.RecordsActions
import com.wildlife.feasibility.ui.screens.records.RecordsActivity
import com.wildlife.feasibility.ui.screens.records.RecordsUiState
import com.wildlife.feasibility.ui.screens.records.records
import com.wildlife.feasibility.ui.theme.AlbumTheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Pictures of the profile and the awards with invented sightings, in `app/build/screenshots/card-*.png`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CardScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val images = SampleImages()

    private val catalogue = Catalogue(ApplicationProvider.getApplicationContext())
    private val content = catalogue.gameContent()

    private fun state(sightings: List<Observation>, login: String? = "ocell"): RecordsUiState {
        val newestFirst = sightings.sortedByDescending(Observation::observedOn)
        val progress = calculateProgress(newestFirst, content)
        return RecordsUiState(
            loading = false, login = login, downloaded = true, syncedAtMs = NOW_MS - 1, today = LocalDate.of(2026, 12, 26),
            rank = RankLevel.of(progress.step), rankProgress = progress.stepFraction, progress = progress,
            records = records(
                Snapshot(null, newestFirst, content, progress), catalogue,
                placeNames = mapOf("41.40,2.20" to PlaceName("41.40,2.20", "ca", "Sant Cugat del Vallès", null, null, null)),
            ),
        )
    }

    /** One of every [step] species of a region, on days spread over three years. */
    private fun seen(region: String, place: Long, step: Int, firstId: Long, extra: Set<Long> = emptySet()): List<Observation> {
        val taxa = catalogue.taxa(region).map { it.taxonId }
        return (taxa.filterIndexed { i, _ -> i % step == 0 } + extra).distinct().mapIndexed { i, taxonId ->
            testObservation(firstId + i, taxonId, place).copy(
                observedOn = LocalDate.of(2024, 1, 5).plusDays(i * 1080L / (taxa.size / step + extra.size)).toString(),
                latitude = 41.4, longitude = 2.2, photoUrl = "https://photos.test/${firstId + i}/medium.jpg",
            )
        }
    }

    private val icons = content.guides.first { it.regionKey == "mediterranean_europe" }.icons
    private val full by lazy {
        val once = seen("mediterranean_europe", SPAIN, 12, 1, icons) + seen("east_africa", KENYA, 40, 1_000)
        // Three species seen five, four and three times.
        val again = once.take(3).flatMapIndexed { i, first ->
            List(4 - i) { first.copy(id = 2_000L + 10 * i + it, uuid = "again-$i-$it", observedOn = "2026-0${it + 3}-10") }
        }
        state(once + again)
    }
    private val few by lazy { state(seen("mediterranean_europe", SPAIN, 200, 1)) }
    private val explorer by lazy { state(seen("mediterranean_europe", SPAIN, 100, 1)) }
    private val none by lazy { state(emptyList()) }

    private fun RecordsUiState.award(award: Award) = records!!.awards.first { it.award == award }

    private class Shot(val name: String, val content: @Composable () -> Unit)

    private fun profile(name: String, state: () -> RecordsUiState) =
        Shot(name) { ProfileScreen(state(), RecordsActions(), RecordsActivity(nowMs = NOW_MS)) }

    private fun settings(name: String, localData: LocalDataInventory? = phoneData, state: () -> RecordsUiState) = Shot(name) {
        SettingsScreen(state(), ThemeChoice.SYSTEM, null, true, localData, localData != null, RecordsActions(), SettingsActions(onTryCelebration = {}), NOW_MS)
    }

    private fun data(name: String, activity: RecordsActivity = RecordsActivity(nowMs = NOW_MS), state: () -> RecordsUiState) =
        Shot(name) { DataScreen(state(), activity, RecordsActions(), SettingsActions()) }

    /** What a sheet has inside, because a picture of the page leaves the sheet out. */
    private fun sheet(name: String, title: Int, content: @Composable () -> Unit) = Shot(name) {
        AlbumTheme(null) { AlbumBackground { WildlifeSheetContent(stringResource(title), Modifier.background(AlbumTheme.colors.surface).verticalScroll(rememberScrollState())) { content() } } }
    }

    /** The last search of this month, with every fifth species still to find. */
    private val nearby by lazy {
        val missing = full.records!!.goals.filter { it.regionKey == "mediterranean_europe" }.flatMap { it.missing }
            .distinctBy { it.taxonId }.filterIndexed { i, _ -> i % 5 == 0 }
        NearbyResults("mediterranean_europe", 25, 12, full.today, missing.map { Reported(it, 3, false, null) }, emptyList())
    }

    private val main = listOf(
        profile("profile") { full }, Shot("awards") { AwardsScreen(full, RecordsActions()) },
        Shot("statistics") { StatisticsScreen(full, RecordsActions()) }, Shot("goals") { GoalsScreen(full, nearby, RecordsActions()) },
        Shot("once") { SeenOnceScreen(full, RecordsActions()) }, settings("settings") { full }, data("data") { full },
        Shot("credits") { CreditsScreen({}, {}) },
        sheet("sheet-ranks", R.string.ranks_title) { Ranks(RankLevel(Rank.Tracker, 2)) },
        sheet("sheet-name", R.string.name_title) { NameForm("Nora", "ocell") {} },
        sheet("sheet-award", R.string.award_land_birds) { AwardExplained(full.award(Award.LandBirds), RecordsActions()) },
        sheet("sheet-award-year", R.string.award_all_year) { AwardExplained(few.award(Award.AllYear), RecordsActions()) },
        sheet("sheet-award-region", R.string.region_mediterranean_europe) { AwardExplained(full.award(Award.Region), RecordsActions()) },
        sheet("sheet-delete", R.string.delete_question) { DeleteForm({}, {}) },
        sheet("sheet-images", R.string.settings_images) {
            Confirmation(R.string.images_text, R.string.images_keep, R.string.images_free, {}, {})
        },
    )

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h2100dp-xhdpi")
    fun phone() = capture("", main + profile("explorer") { explorer })

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun others() = capture(
        "",
        listOf(
            profile("none") { none }, profile("not-linked") { none.copy(login = null, name = null) }, profile("few") { few },
            profile("old-data") { few.copy(syncedAtMs = NOW_MS - 9 * DAY_MS) },
            profile("loading") { RecordsUiState() }, profile("failed") { RecordsUiState(loading = false, failed = true) },
            Shot("statistics-few") { StatisticsScreen(few, RecordsActions()) }, Shot("goals-few") { GoalsScreen(few, null, RecordsActions()) },
            settings("settings-not-linked") { none.copy(login = null, name = null) },
            settings("settings-failed", null) { RecordsUiState(loading = false, failed = true) },
            data("data-old") { few.copy(syncedAtMs = NOW_MS - 3 * DAY_MS) },
            data("data-failed", RecordsActivity(syncFailed = true, nowMs = NOW_MS)) { few.copy(syncedAtMs = NOW_MS - 9 * DAY_MS) },
            data("data-updating", RecordsActivity(syncing = true, nowMs = NOW_MS)) { few },
            data("data-never", RecordsActivity(syncFailed = true, nowMs = NOW_MS)) { none.copy(syncedAtMs = null) },
            Shot("awards-none") { AwardsScreen(none, RecordsActions()) },
        ),
        themes = listOf(false),
    )

    @Test
    @Config(sdk = [34], qualifiers = "en-w360dp-h2100dp-xhdpi")
    fun smallPhoneInEnglish() = capture("-small-en", main, themes = listOf(false))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h4800dp-xhdpi")
    fun veryLargeText() = capture("-very-large", main, 1.8f, listOf(false))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w892dp-h412dp-land-xhdpi")
    fun landscape() = capture("-landscape", main, themes = listOf(false))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun everythingLeadsSomewhere() {
        val opened = mutableListOf<String>()
        composeRule.setContent {
            ProfileScreen(
                full,
                RecordsActions(
                    onSettings = { opened += "settings" }, onBack = { opened += "back" }, onPlaces = { opened += "places" },
                    onAwards = { opened += "awards" }, onRegion = { opened += it }, onGoal = { opened += "goal" },
                    onName = { opened += it }, onGoals = { opened += "goals" }, onStatistics = { opened += "statistics" }, onData = { opened += "data" },
                ),
            )
        }
        val page = composeRule.onAllNodes(hasScrollToIndexAction()).onFirst()
        composeRule.onNodeWithContentDescription("Configuració").performClick()
        composeRule.onNodeWithContentDescription("Enrere").performClick()
        composeRule.onNodeWithText("ocell").performClick()
        composeRule.onNode(hasSetTextAction()).performTextReplacement("Nora")
        composeRule.onNodeWithText("Desa").performClick()
        composeRule.onNodeWithText("països").performClick()
        composeRule.onNodeWithText("espècies").performClick()
        page.performScrollToNode(hasText("El teu objectiu"))
        composeRule.onNodeWithText("Canvia").performClick()
        composeRule.onNodeWithText("Imprescindibles, ", substring = true).performClick()
        page.performScrollToNode(hasText("Insígnies"))
        composeRule.onNodeWithText(" de ${full.records!!.awards.size * AWARD_STARS} estrelles", substring = true).performClick()
        page.performScrollToNode(hasText("Estadístiques"))
        composeRule.onNodeWithText("Estadístiques").performClick()
        composeRule.onNodeWithText("iNaturalist").performClick()
        assertEquals(listOf("settings", "back", "Nora", "places", "statistics", "goals", "goal", "awards", "statistics", "data"), opened)
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun theBadgeOfARegionLeadsToIt() {
        val opened = mutableListOf<String>()
        composeRule.setContent { AwardsScreen(full, RecordsActions(onRegion = { opened += it })) }
        composeRule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToNode(hasText("Europa mediterrània"))
        composeRule.onNodeWithText("Europa mediterrània").performClick()
        composeRule.onNodeWithText("Mira ", substring = true).performClick()
        assertEquals(listOf("mediterranean_europe"), opened)
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun aGoalIsChosenAndAMonthIsRead() {
        val chosen = mutableListOf<String?>()
        var page by mutableStateOf(0)
        composeRule.setContent {
            if (page == 0) GoalsScreen(full, nearby, RecordsActions(onChooseGoal = { chosen += it.seriesKey }))
            else StatisticsScreen(full, RecordsActions())
        }
        composeRule.onAllNodes(isSelected()).assertCountEquals(1)
        composeRule.onAllNodes(isSelectable())[1].performClick()
        assertEquals(1, chosen.filterNotNull().size)

        page = 1
        composeRule.onNodeWithText("Desembre de 2026: 96 espècies").assertExists()
        composeRule.onNode(hasContentDescription("Espècies trobades en acabar cada any", substring = true))
            .performTouchInput { click(Offset(1f, 100f)) }
        composeRule.onNodeWithText("Gener de 2024", substring = true).assertExists()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h2100dp-xhdpi")
    fun settingsAreChangedAndNothingIsDeletedByMistake() {
        val done = mutableListOf<Any?>()
        val actions = RecordsActions(onData = { done += "data" }, onSync = { done += "sync" }, onBack = { done += "back" })
        val settings = SettingsActions(
            onTheme = { done += it }, onLanguage = { done += it }, onHomeMap = { done += "map $it" }, onPermissions = { done += "permissions" },
            onFreeImages = { done += "images" }, onCredits = { done += "credits" }, onPublicProfile = { done += "profile" },
            onCopyReport = { done += "report" }, onDelete = { done += "delete" }, onUnlink = { done += "unlink" },
            onTryCelebration = { done += it }, onTryRegions = { done += "regions" },
        )
        var page by mutableStateOf(0)
        composeRule.setContent {
            if (page == 0) SettingsScreen(full, ThemeChoice.DARK, "ca", true, phoneData, true, actions, settings, NOW_MS)
            else DataScreen(full, RecordsActivity(nowMs = NOW_MS), actions, settings)
        }
        fun press(vararg texts: String) = texts.forEach { composeRule.onNodeWithText(it).performClick() }

        press("Clar", "Com el telèfon", "Idioma", "English", "Portada d’Inici", "Última espècie", "iNaturalist", "Ubicació", "Imatges desades", "Conserva-les")
        press("Imatges desades", "Allibera l’espai", "Fonts i llicències", "Copia l’informe d’errors", "Prova celebracions i regions", "Icona nova")
        press("Prova celebracions i regions", "Mapa amb regions completes")
        press("Esborra les dades de Wildlife", "Esborra-ho tot")
        composeRule.onNode(hasSetTextAction()).performTextReplacement("esborr")
        press("Esborra-ho tot", "Conserva-les")
        assertEquals(
            listOf(ThemeChoice.LIGHT, ThemeChoice.SYSTEM, "en", "map false", "data", "permissions", "images", "credits", "report", CelebrationTrial.ICON, "regions"),
            done,
        )
        press("Esborra les dades de Wildlife")
        composeRule.onNode(hasSetTextAction()).performTextReplacement("esborra ")
        press("Esborra-ho tot")
        page = 1
        press("Actualitza ara", "Perfil públic a iNaturalist")
        press("Desenllaça el compte", "Continua enllaçat", "Desenllaça el compte", "Desenllaça")
        assertEquals(listOf("delete", "sync", "profile", "unlink"), done.drop(11))
    }

    private fun capture(suffix: String, shots: List<Shot>, fontScale: Float = 1f, themes: List<Boolean> = listOf(false, true)) {
        var shown by mutableStateOf(shots.first() to false)
        composeRule.setContent {
            key(shown) { ScaledFont(fontScale) { SystemTheme(dark = shown.second) { shown.first.content() } } }
        }
        for (shot in shots) for (dark in themes) {
            shown = shot to dark
            composeRule.waitForIdle()
            composeRule.onRoot().capturePage("build/screenshots/card-${shot.name}${if (dark) "-dark" else ""}$suffix.png")
        }
    }

    private companion object {
        const val SPAIN = 6774L
        const val DAY_MS = 24L * 60 * 60 * 1_000
        const val NOW_MS = 1_798_300_000_000L
        val phoneData = LocalDataInventory(
            appVersionName = "1.0", imageCacheBytes = 84L * 1024 * 1024, imageCacheCapacityBytes = 250L * 1024 * 1024,
        )
        const val KENYA = 7042L
    }
}
