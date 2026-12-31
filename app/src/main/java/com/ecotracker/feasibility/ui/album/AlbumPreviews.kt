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
import androidx.compose.material3.Icon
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
import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ShortCredit
import com.wildlife.feasibility.game.RANK_STEPS
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.game.posterLayers
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumRegions
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.CelebrationTheme
import com.wildlife.feasibility.ui.theme.CompletedPageTheme
import com.wildlife.feasibility.ui.theme.RegionTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import com.wildlife.feasibility.ui.theme.celebrationColors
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

@Preview(heightDp = 700) @Composable private fun PhotosLight() = AlbumTheme(dark = false) { PhotoPieces() }
@Preview(heightDp = 700) @Composable private fun PhotosDark() = AlbumTheme(dark = true) { PhotoPieces() }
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

/** Region posters at different levels of progress, the ranks and the awards. */
@Composable
internal fun ArtPieces() = Page {
    RegionRow(AlbumRegions.MEDITERRANEAN, 300, listOf("300 de 798 espècies", "Icones 3 de 5, imprescindibles 10 de 10"), {}, here = true)
    RegionRow(AlbumRegions.CARIBBEAN, 0, listOf("800 espècies per trobar"), {})
    Row(Modifier.padding(horizontal = WildlifeSpacing.Screen), Arrangement.spacedBy(WildlifeSpacing.Small)) {
        SearchButton("Cerca una regió o una espècie", {}, Modifier.weight(1f))
        SmallButton(AlbumIcons.INaturalist, "Obre iNaturalist", "Obre iNaturalist", {})
    }
    listOf(
        AlbumRegions.MEDITERRANEAN to listOf(300, 60),
        AlbumRegions.EAST_AFRICA to listOf(300, 30),
        AlbumRegions.CARIBBEAN to listOf(300, 0),
        AlbumRegions.NORTH_AMERICA to listOf(300, 0),
        AlbumRegions.BOREAL_EUROPE to listOf(300, 0),
        AlbumRegions.EASTERN_EUROPE_STEPPE to listOf(300, 0),
        AlbumRegions.SIBERIA_BOREAL_ASIA to listOf(300, 0),
        AlbumRegions.MAGHREB_SAHARA to listOf(300, 0),
        AlbumRegions.SAHEL to listOf(300, 0),
        AlbumRegions.WEST_CENTRAL_TROPICAL_AFRICA to listOf(300, 0),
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
                    RankEmblem(RankLevel(rank), Modifier.size(72.dp))
                    Text(stringResource(rank.title), style = AlbumTheme.type.credit)
                }
            }
            if (row == 1) RankEmblem(RankLevel(Rank.Tracker, 2), Modifier.weight(1f).padding(horizontal = 8.dp), progress = 0.6f)
        }
    }
    // The other two levels, and the ranks still to come.
    for (level in 2..RANK_STEPS) {
        Row(Modifier.padding(horizontal = WildlifeSpacing.Screen)) {
            Rank.entries.forEach { RankEmblem(RankLevel(it, level.coerceAtMost(it.levels)), Modifier.weight(1f).padding(2.dp)) }
        }
    }
    Row(Modifier.padding(horizontal = WildlifeSpacing.Screen)) {
        Rank.entries.forEach { RankEmblem(RankLevel(it), Modifier.weight(1f).padding(2.dp), reached = false) }
    }
    SectionHeader("Insígnies")
    Award.entries.chunked(3).forEach { awards ->
        Row(Modifier.padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Small)) {
            awards.forEach { award ->
                val stars = award.ordinal % (AWARD_STARS + 1)
                val region = AlbumRegions.EAST_AFRICA.takeIf { award == Award.Region }
                AwardBadge(award, stars, (4 to 10).takeIf { stars < AWARD_STARS }, Modifier.weight(1f), regionKey = region)
            }
        }
    }
    Row(Modifier.padding(horizontal = WildlifeSpacing.Screen)) {
        for (stars in 0..AWARD_STARS) AwardEmblem(Award.Region, stars, Modifier.weight(1f), AlbumRegions.TEMPERATE_EUROPE)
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
        Box(Modifier.padding(horizontal = WildlifeSpacing.Screen).width(240.dp)) {
            LargeCard(it, "Erithacus rubecula") { UserPhoto(it.photoUrl, it.group, Modifier.fillMaxWidth().height(200.dp)) }
            EarnedStamp(it)
        }
    }
    SectionHeader("La gran, amb qui ha fet la foto")
    species.first { !it.found }.let {
        Box(Modifier.padding(horizontal = WildlifeSpacing.Screen).width(240.dp)) {
            LargeCard(it, "Lynx pardinus", credit = ShortCredit("Anna Roca", "CC BY-SA")) {
                UserPhoto(null, it.group, Modifier.fillMaxWidth().height(200.dp))
            }
        }
    }
    SectionHeader("Un carrusel", action = "Totes", onAction = {})
    Carousel(species, SpeciesCardModel::taxonId, AlbumDimens.CarouselCard) { it, modifier -> SpeciesCard(it, {}, modifier) }
    SectionHeader("Un carrusel curt")
    Carousel(species.take(2), SpeciesCardModel::taxonId, AlbumDimens.CarouselSmall, onAll = {}) { it, modifier -> SpeciesCard(it, {}, modifier) }
    Row(Modifier.padding(WildlifeSpacing.Screen), Arrangement.spacedBy(WildlifeSpacing.Small)) {
        DoorButton(AlbumIcons.Chart, "Estadístiques", "Anys, mesos i dies", {}, Modifier.weight(1f))
        DoorButton(AlbumIcons.INaturalist, "iNaturalist", "Al dia", {}, Modifier.weight(1f))
    }
    ProgressDoor("Ànecs, oques i cignes", 17, 33, {}) { Icon(AlbumIcons.Paw, null) }
    StepList(
        listOf(Step(AlbumIcons.Photos, "Tria les fotos", "D’un sol animal."), Step(AlbumIcons.Globe, "Entra a la teva regió", "Quan sigui pública.")),
        Modifier.padding(WildlifeSpacing.Screen),
    )
    StepLine(listOf("Compartida", "Pública", "A la regió"), done = 1)
    for (color in listOf(0f, 0.4f, 1f)) RegionLandscape(Modifier.padding(WildlifeSpacing.Small).fillMaxWidth().height(100.dp), color)
    CompletedPageTheme {
        Column(Modifier.padding(WildlifeSpacing.Small).background(AlbumTheme.colors.page, AlbumShapes.Card).padding(vertical = WildlifeSpacing.Card)) {
            SectionHeader("Pàgina completa", small = true, progress = 5 to 5)
            Cards(species.filter { it.photoUrl != null }.take(three.count).mapIndexed { i, it -> it.copy(found = true, icon = i < 2) }, three)
        }
    }
    SectionHeader("Text molt gran")
    species.take(2).forEach { Cards(listOf(it), SpeciesColumns(1, SpeciesCardSize.Row)) }
}

@Composable
private fun Cards(species: List<SpeciesCardModel>, columns: SpeciesColumns) =
    SpeciesCardRow(species, columns, {}, Modifier.padding(horizontal = WildlifeSpacing.Screen))

/** What Collection, the regions and the search are made of: series, regions, results and the map. */
@Composable
internal fun ListPieces() = Page {
    val species = sampleSpecies()
    val three = rememberSpeciesColumns(3)
    SectionHeader("Ungulats i elefants", small = true, progress = 2 to 9)
    SpeciesCardRow(
        species.take(three.count - 1), three, {}, Modifier.padding(horizontal = WildlifeSpacing.Screen),
    ) { RestCard(7, {}, it, three.size) }
    SpeciesCardRow(species.take(three.count - 1), three, {}, Modifier.padding(horizontal = WildlifeSpacing.Screen)) {
        RestCard(null, {}, it, three.size)
    }
    SectionHeader("Rapinyaires diürnes", small = true, progress = 12 to 30, open = true) {}
    SectionHeader("Limícoles", small = true, progress = 3 to 35, open = false) {}
    SectionHeader("Completa", small = true, progress = 5 to 5)
    SectionHeader("2025", detail = "12 espècies noves")
    SectionHeader("Doñana i Andújar", detail = "3-5 maig 2025") {}
    species.take(3).forEach {
        SpeciesRow(it, AnnotatedString("Europa mediterrània"), {}, match = listOf(0..2))
    }
    AreaMap(
        MapMarks(
            own = mapOf(GeoPoint(2.2f, 41.4f) to null), stars = true, common = List(5) { CommonArea(GeoPoint(-6.4f + it, 37f), it) },
        ),
        "Mapa", "Cada punt és una zona d’uns 10 km, no el lloc exacte.",
    )
    PhotoMap(
        listOf(
            MapPhoto(GeoPoint(2.2f, 41.4f), null, "birds", 12, wide = false, place = "Barcelona"),
            MapPhoto(GeoPoint(-6.4f, 37f), null, "mammals", 1, wide = true, place = "Doñana"),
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
    WildlifeLoading("S’està obrint la regió…")
}

/** Buttons, tabs, filters, strips and messages, and the two pages with colours of their own. */
@Composable
internal fun ControlPieces() = Page {
    var tab by remember { mutableIntStateOf(0) }
    var filter by remember { mutableIntStateOf(1) }
    val side = Modifier.padding(horizontal = WildlifeSpacing.Screen)
    MainPageTitle("Aquesta setmana fa 2 anys", RankLevel(Rank.Tracker, 2), 0.6f, {}, Notice(AlbumIcons.Clock, "Dades de fa 9 dies"))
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
    IconTabs(listOf(AlbumIcons.TwoColumns to "Targetes", AlbumIcons.Index to "Quadrets"), tab % 2, { tab = it }, side)
    WildlifeButton("Obre la regió", {}, side)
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
    Row(side.fillMaxWidth(), Arrangement.SpaceBetween) {
        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { PageDots(3, { it }) }
    }
    WildlifeStrip(AlbumIcons.Offline, "Sense connexió. Pots veure tot el que ja és al telèfon.", side.padding(top = 12.dp))
    WildlifeStrip(AlbumIcons.Clock, "Dades de fa 9 dies", side.padding(top = 8.dp), action = "Per què?")
    Column(side.padding(top = 12.dp)) {
        FactRow(AlbumIcons.Star, "Imprescindible de la regió")
        FactRow(AlbumIcons.Index, "Tords, pit-rojos i papamosques: 8 de 30") {}
    }
        ListRow("Ubicació", "Permesa", icon = AlbumIcons.Place, note = "Per saber a quina regió ets") {}
    ListRow("Esborra les dades de Wildlife", icon = AlbumIcons.Bin, danger = true) {}
    WildlifeButton("Esborra-ho tot", {}, Modifier.padding(WildlifeSpacing.Screen), danger = true)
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
    SearchField("fals", {}, "Cerca els teus animals", side.padding(top = 12.dp), onClose = {})
    Column(side.background(AlbumTheme.colors.surface, AlbumShapes.Large).padding(horizontal = WildlifeSpacing.Screen)) {
        ChoiceTitle("Columnes", Modifier.padding(top = WildlifeSpacing.Small))
        ChoiceRow("Dues", true, {}) { Icon(AlbumIcons.TwoColumns, null) }
        ChoiceRow("Tres", false, {}) { Icon(AlbumIcons.ThreeColumns, null) }
        RarityChoices(setOf(EncounterRarity.RARE, EncounterRarity.VERY_RARE)) {}
    }
    IconPanel(
        AlbumIcons.NoMap, "Sense ubicació pública", "No surt al mapa.", side.padding(top = 12.dp),
    )
    IconPanel(AlbumIcons.Route, "Delta de l’Ebre", "Sortida · 3 de maig de 2026", side.padding(vertical = 12.dp), onClick = {})
    Pill(AlbumIcons.Paw, "Espècie nova", side.padding(bottom = 12.dp), end = "+100")
    CelebrationTheme(celebrationColors(null)) { ColouredPage("Àguila cuabarrada", "La primera que trobes") }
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
            card(2599, 192, "Blauet", "birds", found = true).copy(essential = true),
            card(41975, 364, "Linx ibèric", "mammals", found = true, icon = true).copy(rarity = EncounterRarity.VERY_RARE),
            card(73222, 90, "Flamenc rosat", "birds", found = false).copy(essential = true),
            card(42350, 378, "Cabra salvatge", "mammals", found = false, icon = true),
            card(2191, 194, "Abellerol", "birds", found = false),
            card(27726, 605, "Salamandra", "amphibians", found = true).copy(rarity = EncounterRarity.RARE),
            card(7278, 253, "Mallerenga cuallarga o senyoreta", "birds", found = true),
            card(1473498, 529, "Podarcis lusitanicus", "reptiles", found = false).copy(nameIsScientific = true),
            card(100119, 759, "Anfós", "fish", found = true).copy(photoUrl = null),
            card(40677, 425, "Ratpenat de ferradura mediterrani", "mammals", found = false),
            card(144467, 38, "Àguila cuabarrada", "birds", found = true, icon = true),
        )
    }
}

@Composable
private fun PhotoPieces() = Column(Modifier.background(AlbumTheme.colors.page).padding(16.dp), Arrangement.spacedBy(12.dp)) {
    PhotoCard(1.5f, photo = { UserPhoto(null, "birds", Modifier.fillMaxSize()) }) {
        Column(Modifier.padding(12.dp)) {
            Text("Doñana", style = AlbumTheme.type.pageTitle)
            Fact(AlbumIcons.Calendar, "18 de gener de 2026")
        }
        NumberStrip(
            listOf(
                StripNumber(AlbumIcons.Photos, 4, "observacions"), StripNumber(AlbumIcons.Paw, 2, "espècies"),
                StripNumber(AlbumIcons.Album, 1, "nova"),
            ),
        )
    }
    PhotoTile(null, "birds", "Pit-roig", listOf("Nova", "Sense foto"), "obrir", {}, Modifier.fillMaxWidth().height(140.dp))
}
