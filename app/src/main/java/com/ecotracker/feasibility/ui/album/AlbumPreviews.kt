package com.wildlife.feasibility.ui.album

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.game.posterLayers
import com.wildlife.feasibility.ui.theme.AlbumRegions
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.AlwaysDark
import com.wildlife.feasibility.ui.theme.CelebrationTheme
import com.wildlife.feasibility.ui.theme.CompletedPageTheme
import com.wildlife.feasibility.ui.theme.RegionTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import java.util.Locale

/*
 * Every Àlbum piece on four pages. No screen uses this file: the texts and counts are samples, and
 * the catalogue's reference photos stand in for the user's own.
 */

@Preview(heightDp = 1500) @Composable private fun ArtLight() = AlbumTheme(dark = false) { ArtPieces() }
@Preview(heightDp = 1500) @Composable private fun ArtDark() = AlbumTheme(dark = true) { ArtPieces() }
@Preview(heightDp = 1900) @Composable private fun CardsLight() = AlbumTheme(dark = false) { CardPieces() }
@Preview(heightDp = 1900) @Composable private fun CardsDark() = AlbumTheme(dark = true) { CardPieces() }
@Preview(heightDp = 1500) @Composable private fun ControlsLight() = AlbumTheme(dark = false) { ControlPieces() }
@Preview(heightDp = 1500) @Composable private fun ControlsDark() = AlbumTheme(dark = true) { ControlPieces() }

@Preview(heightDp = 1200) @Composable private fun ListsLight() = AlbumTheme(dark = false) { ListPieces() }
@Preview(heightDp = 1200) @Composable private fun ListsDark() = AlbumTheme(dark = true) { ListPieces() }

@Composable
private fun Page(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier
        .fillMaxSize()
        .background(AlbumTheme.colors.page)
        .systemBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(bottom = WildlifeSpacing.Large),
    content = content,
)

/** The posters of the three regions at several moments, the ranks and the awards. */
@Composable
internal fun ArtPieces() = Page {
    listOf(
        AlbumRegions.MEDITERRANEAN to listOf(300, 60),
        AlbumRegions.EAST_AFRICA to listOf(300, 30),
        AlbumRegions.CARIBBEAN to listOf(300, 0),
    ).forEach { (region, counts) ->
        RegionTheme(region) {
            Row(
                Modifier.background(AlbumTheme.colors.page).padding(WildlifeSpacing.Small),
                horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
            ) {
                counts.forEach { found ->
                    Column(Modifier.weight(1f)) {
                        RegionPoster(region, posterLayers(found), Modifier.height(130.dp))
                        Text(regionName(region), style = AlbumTheme.type.series)
                        RegionPosterCaption(found)
                    }
                }
            }
        }
    }
    SectionHeader("Rangs")
    Rank.entries.chunked(4).forEachIndexed { row, ranks ->
        Row(Modifier.padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Micro)) {
            ranks.forEach { rank ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    RankEmblem(rank, Modifier.size(72.dp))
                    Text(stringResource(rank.title), style = AlbumTheme.type.credit)
                }
            }
            if (row == 1) RankEmblem(Rank.Tracker, Modifier.weight(1f).padding(horizontal = 8.dp), progress = 0.6f)
        }
    }
    Row(Modifier.padding(horizontal = WildlifeSpacing.Screen)) {
        Rank.entries.forEach { RankEmblem(it, Modifier.weight(1f).padding(2.dp), reached = it <= Rank.Tracker) }
    }
    SectionHeader("Distincions")
    Award.entries.chunked(3).forEachIndexed { row, awards ->
        Row(Modifier.padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Small)) {
            awards.forEach { AwardBadge(it, if (row == 0) 5 else 3, 5, Modifier.weight(1f), detail = "Europa mediterrània") }
        }
    }
    Row(Modifier.padding(horizontal = WildlifeSpacing.Screen)) {
        Award.entries.forEach { AwardDisc(it, true, Modifier.weight(1f).height(56.dp)) }
    }
}

/** Found, Icon and missing cards in each size, and the cards of a completed page. */
@Composable
internal fun CardPieces() = Page {
    val species = sampleSpecies()
    var columns by remember { mutableIntStateOf(3) }
    val three = rememberSpeciesColumns(columns)
    SectionHeader("Tres columnes", action = "Canvia", onAction = { columns = 5 - columns })
    species.take(9).chunked(three.count).forEach { Cards(it, three) }
    SectionHeader("Dues columnes")
    species.filter { it.taxonId in setOf(2599L, 41975L, 27726L, 40677L) }
        .map { if (it.found) it.copy(line = "24 des. 2024") else it }
        .chunked(rememberSpeciesColumns(2).count)
        .forEach { Cards(it, rememberSpeciesColumns(2)) }
    SectionHeader("La gran")
    species.first { it.found }.let {
        LargeCard(it, "Erithacus rubecula", Modifier.padding(horizontal = WildlifeSpacing.Screen).width(240.dp)) {
            UserPhoto(it.photoUrl, it.group, Modifier.fillMaxWidth().height(200.dp))
        }
    }
    SectionHeader("De cinc en cinc")
    Five(species.drop(1).take(5))
    CompletedPageTheme {
        Column(
            Modifier
                .padding(WildlifeSpacing.Small)
                .background(AlbumTheme.colors.page, AlbumShapes.Panel)
                .padding(vertical = WildlifeSpacing.Card),
        ) {
            Text("Pàgina completa", Modifier.padding(start = 16.dp, bottom = 12.dp), style = AlbumTheme.type.series)
            Five(species.filter { it.photoUrl != null }.take(5).mapIndexed { i, it -> it.copy(found = true, icon = i < 3) })
        }
    }
    SectionHeader("Text molt gran")
    species.take(2).forEach { Cards(listOf(it), SpeciesColumns(1, SpeciesCardSize.Row)) }
}

@Composable
private fun Cards(species: List<SpeciesCardModel>, columns: SpeciesColumns) =
    SpeciesCardRow(species, columns, {}, Modifier.padding(horizontal = WildlifeSpacing.Screen))

@Composable
private fun Five(species: List<SpeciesCardModel>) {
    val columns = rememberSpeciesColumns(5)
    species.chunked(columns.count).forEach { Cards(it, columns) }
}

/** What Collection, the regions and the search are made of: series, regions, results and the map. */
@Composable
internal fun ListPieces() = Page {
    val species = sampleSpecies()
    val three = rememberSpeciesColumns(3)
    SeriesHeader("Ungulats i elefants", found = 2, total = 9)
    SpeciesCardRow(
        species.take(three.count - 1), three, {}, Modifier.padding(horizontal = WildlifeSpacing.Screen), rest = 7,
    )
    SeriesHeader("Rapinyaires diürnes", found = 12, total = 30)
    species.take(3).forEach {
        SpeciesRow(it, AnnotatedString("Europa mediterrània"), {}, match = 0..2)
    }
    LandMap(
        MapWindow.World, "Mapa", Modifier.fillMaxWidth().height(260.dp).padding(vertical = WildlifeSpacing.Card),
        regions = mapOf(
            AlbumRegions.MEDITERRANEAN to RegionOnMap.Found, AlbumRegions.CARIBBEAN to RegionOnMap.ToFind,
        ),
        points = listOf(GeoPoint(2.2f, 41.4f)),
    )
    PhotoMap(
        listOf(
            MapPhoto(GeoPoint(2.2f, 41.4f), null, "birds", 12, wide = false),
            MapPhoto(GeoPoint(-6.4f, 37f), null, "mammals", 1, wide = true),
        ),
        "Mapa amb fotos", { "Lloc" }, { _, _ -> true }, Modifier.fillMaxWidth().height(260.dp),
    )
    RegionCard(
        AlbumRegions.EAST_AFRICA, 60, "60 espècies, 4 de 10 imprescindibles", {},
        Modifier.padding(horizontal = WildlifeSpacing.Screen),
    )
    Row(Modifier.padding(WildlifeSpacing.Screen), Arrangement.spacedBy(WildlifeSpacing.Small)) {
        SightingCard(
            species[0].photoUrl, "birds", "Roses", listOf("3 de maig 2025"), "Mostra", {}, Modifier.weight(1f),
        )
        SightingCard(null, "birds", "9 de febr. 2024", listOf("Sense foto"), "Mostra", {}, Modifier.weight(1f))
    }
    MonthStrip(
        listOf(1, 1, 0, 0, 4, 2, 0, 0, 0, 0, 1, 0), "Mesos", Locale("ca"),
        Modifier.padding(horizontal = WildlifeSpacing.Screen),
    )
    WildlifeLoading("S’està obrint l’àlbum…")
}

/** Buttons, tabs, filters, strips and messages, and the two pages with colours of their own. */
@Composable
internal fun ControlPieces() = Page {
    var tab by remember { mutableIntStateOf(0) }
    var filter by remember { mutableIntStateOf(1) }
    val side = Modifier.padding(horizontal = WildlifeSpacing.Screen)
    SectionHeader("Acabades d’afegir", action = "Col·lecció")
    FilterRow(
        listOf(
            FilterOption("Totes", count = 48),
            FilterOption(stringResource(R.string.group_birds), "birds", 31),
            FilterOption(stringResource(R.string.group_mammals), "mammals", 9),
            FilterOption(stringResource(R.string.group_reptiles), "reptiles", 5),
            FilterOption(stringResource(R.string.group_fish), "fish", 3),
        ),
        filter, { filter = it },
    )
    SegmentedTabs(listOf("Totes", "Trobades", "Per trobar"), tab, { tab = it }, side.padding(vertical = 12.dp))
    WildlifeButton("Obre l’àlbum", {}, side)
    WildlifeButton("Afegeix fotos", {}, side.padding(vertical = 12.dp), secondary = true)
    Row(side.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        listOf(AlbumIcons.Back, AlbumIcons.Search, AlbumIcons.Settings, AlbumIcons.Map, AlbumIcons.Timeline)
            .forEach { IconCircle(it, "Mostra", {}) }
        IconCircle(AlbumIcons.Close, "Mostra", {}, floating = true)
    }
    Row(side.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        ProgressDots(3, 5)
        ProgressDots(7, 12)
        TextLink("Fes servir el web", {})
    }
    WildlifeStrip(AlbumIcons.Offline, "Sense connexió. Pots veure tot el que ja és al telèfon.", side.padding(top = 12.dp))
    WildlifeStrip(AlbumIcons.Clock, "Dades de fa 9 dies", side.padding(top = 8.dp), action = "Per què?")
    Column(side.padding(top = 12.dp)) {
        FactRow(AlbumIcons.Star, "Imprescindible d’aquest àlbum")
        FactRow(AlbumIcons.Index, "Tords, pit-rojos i papamosques: 8 de 30") {}
    }
    WildlifeMessage(
        "Encara no hi ha cap sortida",
        "Aquí hi haurà cada visita a un lloc, amb les fotos i les espècies d’aquell dia.",
        action = "Enllaça iNaturalist",
    )
    Box(Modifier.background(AlbumTheme.colors.surface, AlbumShapes.Sheet)) {
        WildlifeSheetContent("Ordre i columnes") {
            SegmentedTabs(listOf("Tres columnes", "Dues"), 0, {}, onPanel = true)
        }
    }
    AlwaysDark { ColouredPage("Trobada", "Dissabte 24 de desembre, 10.42") }
    CelebrationTheme { ColouredPage("Àguila cuabarrada", "La primera que trobes") }
}

@Composable
private fun ColouredPage(title: String, text: String) = Column(
    Modifier.fillMaxWidth().background(AlbumTheme.colors.page).padding(WildlifeSpacing.Screen),
    verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
) {
    Text(title, style = AlbumTheme.type.pageTitleLarge)
    Text(text, style = AlbumTheme.type.lead, color = AlbumTheme.colors.inkSoft)
    WildlifeButton("Fet", {})
}

/** Real species of the Mediterranean, with their album number. */
@Composable
private fun sampleSpecies(): List<SpeciesCardModel> {
    val context = LocalContext.current
    return remember {
        // Android Studio's preview cannot open the catalogue, and shows the group drawings.
        val catalogue = runCatching { Catalogue.get(context).apply { taxa(AlbumRegions.MEDITERRANEAN) } }.getOrNull()
        fun card(id: Long, number: Int?, name: String, group: String, found: Boolean, icon: Boolean = false) =
            SpeciesCardModel(
                taxonId = id, number = number, name = name, group = group, found = found, icon = icon,
                photoUrl = catalogue?.images?.get(id)?.photo?.thumbnailUrl.takeIf { found },
                silhouette = catalogue?.images?.get(id)?.silhouette(),
            )
        listOf(
            card(2599, 192, "Blauet", "birds", found = true),
            card(41975, 364, "Linx ibèric", "mammals", found = true, icon = true),
            card(73222, 90, "Flamenc rosat", "birds", found = false),
            card(42350, 378, "Cabra salvatge", "mammals", found = false),
            card(2191, 194, "Abellerol", "birds", found = false),
            card(27726, 605, "Salamandra", "amphibians", found = true),
            card(7278, 253, "Mallerenga cuallarga o senyoreta", "birds", found = true),
            card(1473498, 529, "Podarcis lusitanicus", "reptiles", found = false).copy(nameIsScientific = true),
            card(100119, 759, "Anfós", "fish", found = true).copy(photoUrl = null),
            card(40677, 425, "Ratpenat de ferradura mediterrani", "mammals", found = false),
            card(144467, 38, "Àguila cuabarrada", "birds", found = true, icon = true),
        )
    }
}
