package com.wildlife.feasibility.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * The Àlbum colours by role, from `docs/style.md` §3. A component asks for a role such as [page]
 * or [number] and never checks which region or theme it is in.
 *
 * The colours in `Color.kt` belong to the previous look and leave with its last screen.
 */
@Immutable
data class AlbumColors(
    // The page. These change with the region.
    val page: Color,
    /** Quiet panels: tabs, strips, sheets. */
    val surface: Color,
    /** Behind a photo that is loading. */
    val slot: Color,
    /** Dividers only, never text or the edge of a control. */
    val line: Color,
    val ink: Color,
    val inkSoft: Color,
    /** Numbers and small accented text written on the page. */
    val number: Color,
    /** Bars and filled marks, not text. */
    val accent: Color,

    // Something the user has: a cream card in both themes.
    val card: Color,
    val onCard: Color,
    val onCardSoft: Color,
    val cardNumber: Color,
    val cardRule: Color,
    // An Icon the user has.
    val iconCard: Color,
    val onIconCard: Color,
    val onIconCardSoft: Color,
    val iconCardNumber: Color,

    val button: Color,
    val onButton: Color,
    val nav: Color,
    val navIdle: Color,
    val navActive: Color,

    val silhouette: Color,
    val mapSea: Color,
    val mapLand: Color,
    val mapLandLine: Color,
    /** From a few to many, behind a number: `ink` on the first two and `onButton` on the others. */
    val heat: List<Color>,
    val poster: PosterColors,
) {
    /** The edge of anything still to come, and nothing else. */
    val dash: Color get() = ink.copy(alpha = 0.62f)

    /** The same edge on the large card of a species page. */
    val dashLarge: Color get() = ink.copy(alpha = 0.70f)
}

/** One colour per layer of a region's landscape, from `docs/style.md` §3.3. */
@Immutable
data class PosterColors(
    val sky: Color,
    val sun: Color,
    val horizon: Color,
    val land: Color,
    val landBand: Color,
    val front: Color,
    val frontAccent: Color,
    val trees: Color,
    /** The snow on Kilimanjaro. */
    val snow: Color,
    val animals: Color = Color(0xFF2A1029),
)

/** Colours that are the same on every page and in both themes. */
object AlbumFixedColors {
    val Camera = Color(0xFFC14C25)
    val FirstSightingTag = Color(0xFFA5421F)
    val MapCount = Color(0xFF97401F)
    /** Text on any of the three above. */
    val OnStrong = Color(0xFFFFF5DC)
    /** Behind a bottom sheet. */
    val Scrim = Color(0xB3200D21)
}

private val Aubergine = Color(0xFF3A1838)
private val Gold = Color(0xFFF8C64E)
private val Cream = Color(0xFFFFEABD)
private val DarkOnGold = Color(0xFF2A142C)

/** The regions with a page colour and a landscape of their own. */
object AlbumRegions {
    const val MEDITERRANEAN = "mediterranean_europe"
    const val EAST_AFRICA = "east_africa"
    const val CARIBBEAN = "caribbean"
}

/** Screens of no region, and regions without colours yet, use the Mediterranean set. */
fun albumColors(regionKey: String?, dark: Boolean): AlbumColors = when (regionKey) {
    AlbumRegions.EAST_AFRICA -> if (dark) EastAfricaDark else EastAfricaLight
    AlbumRegions.CARIBBEAN -> if (dark) CaribbeanDark else CaribbeanLight
    else -> if (dark) MediterraneanDark else MediterraneanLight
}

private val MediterraneanLight = AlbumColors(
    page = Color(0xFFF0C973),
    surface = Color(0xFFFBF3E0),
    slot = Color(0xFFE7BC62),
    line = Color(0xFFD2A853),
    ink = Aubergine,
    inkSoft = Color(0xFF5B3056),
    number = Color(0xFF81300F),
    accent = Color(0xFFA03A17),
    card = Color(0xFFFFFBF2),
    onCard = Aubergine,
    onCardSoft = Color(0xFF61365A),
    cardNumber = Color(0xFFA03A17),
    cardRule = Color(0xFFEFDCB4),
    iconCard = Aubergine,
    onIconCard = Cream,
    onIconCardSoft = Color(0xFFE2C4AE),
    iconCardNumber = Gold,
    button = Aubergine,
    onButton = Color(0xFFFFF5DC),
    nav = Aubergine,
    navIdle = Color(0xFFD9B9C4),
    navActive = Cream,
    silhouette = Aubergine,
    mapSea = Color(0xFF3B7F7C),
    mapLand = Color(0xFFF6E1AB),
    mapLandLine = Color(0xFFCDB27A),
    heat = listOf(Color(0xFFF3DFBD), Color(0xFFDFAB87), Color(0xFF9F4A2A), Color(0xFF5F2814)),
    poster = PosterColors(
        sky = Color(0xFFF8E4B2),
        sun = Color(0xFFD15A35),
        horizon = Color(0xFF7A5A74),
        land = Color(0xFF3B7F7C),
        landBand = Color(0xFF4D918B),
        front = Color(0xFF2C524A),
        frontAccent = Color(0xFFC9623F),
        trees = Color(0xFF1F3F39),
        snow = Color(0xFFFFF5DC),
    ),
)

private val MediterraneanDark = MediterraneanLight.copy(
    page = Color(0xFF261829),
    surface = Color(0xFF3A273B),
    slot = Color(0xFF332136),
    line = Color(0xFF523A50),
    ink = Color(0xFFF7E6C4),
    inkSoft = Color(0xFFD3BBA9),
    number = Color(0xFFE2BA62),
    accent = Color(0xFFE2BA62),
    card = Color(0xFFEFE2C8),
    cardRule = Color(0xFFE0CAA0),
    iconCard = Gold,
    onIconCard = DarkOnGold,
    onIconCardSoft = Color(0xFF4A2A3C),
    iconCardNumber = Color(0xFF8A290B),
    button = Color(0xFFE2BA62),
    onButton = Color(0xFF261829),
    nav = Color(0xFF352237),
    navIdle = Color(0xFFCFAEA2),
    navActive = Color(0xFFF7E6C4),
    silhouette = Color(0xFFC9986F),
    mapSea = Color(0xFF1D4648),
    mapLand = Color(0xFF4C3549),
    mapLandLine = Color(0xFF7A5070),
    heat = listOf(Color(0xFF5D3340), Color(0xFF8A4A35), Color(0xFFD99440), Color(0xFFFBD77C)),
    poster = PosterColors(
        sky = Color(0xFF4B2E42),
        sun = Color(0xFFB55C3B),
        horizon = Color(0xFF6C4A60),
        land = Color(0xFF275C5A),
        landBand = Color(0xFF326B68),
        front = Color(0xFF1F3F39),
        frontAccent = Color(0xFFB55C3B),
        trees = Color(0xFF142A26),
        snow = Cream,
    ),
)

private val EastAfricaLight = MediterraneanLight.copy(
    page = Color(0xFFEAB28B),
    slot = Color(0xFFE1A37A),
    line = Color(0xFFC79A78),
    inkSoft = Color(0xFF54294F),
    number = Color(0xFF702708),
    accent = Color(0xFF84351A),
    poster = PosterColors(
        sky = Color(0xFFF5DFC0),
        sun = Color(0xFFB9502F),
        horizon = Color(0xFF6D4A60),
        land = Color(0xFFCD9553),
        landBand = Color(0xFFB1743E),
        front = Color(0xFF663226),
        frontAccent = Color(0xFF663226),
        trees = Color(0xFF3A2237),
        snow = Color(0xFFFFF5DC),
    ),
)

private val EastAfricaDark = MediterraneanDark.copy(
    page = Color(0xFF2C1A15),
    surface = Color(0xFF432A21),
    slot = Color(0xFF3B251E),
    line = Color(0xFF5E4033),
    poster = PosterColors(
        sky = Color(0xFF5D3429),
        sun = Color(0xFFC87A4F),
        horizon = Color(0xFF412739),
        land = Color(0xFF84542E),
        landBand = Color(0xFF6C4025),
        front = Color(0xFF381A13),
        frontAccent = Color(0xFF381A13),
        trees = Color(0xFF1B0F14),
        snow = Cream,
    ),
)

private val CaribbeanLight = MediterraneanLight.copy(
    page = Color(0xFFABD3C2),
    slot = Color(0xFF9AC7B4),
    line = Color(0xFF8FB5A4),
    inkSoft = Color(0xFF4F2A4B),
    number = Color(0xFF76290C),
    accent = Color(0xFF8E3B1D),
    poster = PosterColors(
        sky = Color(0xFFDFECE2),
        sun = Color(0xFFDBA35A),
        horizon = Color(0xFF476F68),
        land = Color(0xFF3C8D87),
        landBand = Color(0xFF5BA49C),
        front = Color(0xFFEFDFBC),
        frontAccent = Color(0xFFCB8061),
        trees = Color(0xFF2A4D47),
        snow = Color(0xFFFFF5DC),
    ),
)

private val CaribbeanDark = MediterraneanDark.copy(
    page = Color(0xFF152829),
    surface = Color(0xFF243F3D),
    slot = Color(0xFF1F3836),
    line = Color(0xFF375652),
    poster = PosterColors(
        sky = Color(0xFF2B514D),
        sun = Color(0xFFD09A55),
        horizon = Color(0xFF1E3C39),
        land = Color(0xFF2C706B),
        landBand = Color(0xFF38807A),
        front = Color(0xFFB89F78),
        frontAccent = Color(0xFFAE6A4C),
        trees = Color(0xFF0F211F),
        snow = Cream,
    ),
)

/** A finished page of Essentials or Icons. Its Icon cards turn gold so that they still stand out. */
internal fun AlbumColors.completedPage(dark: Boolean) = copy(
    page = if (dark) Color(0xFF1B0A1C) else Aubergine,
    ink = Cream,
    inkSoft = Color(0xFFE2C4AE),
    number = Gold,
    accent = Gold,
    iconCard = MediterraneanDark.iconCard,
    onIconCard = MediterraneanDark.onIconCard,
    onIconCardSoft = MediterraneanDark.onIconCardSoft,
    iconCardNumber = MediterraneanDark.iconCardNumber,
)

/** One sighting: always dark, so that the photo leads. */
internal val SightingColors = MediterraneanDark.copy(
    page = Color(0xFF200D21),
    surface = Color(0xFF40233F),
    line = Color(0xFF5C3A57),
    ink = Cream,
    inkSoft = Color(0xFFDCBCA6),
    number = Gold,
    accent = Gold,
    button = Gold,
    onButton = DarkOnGold,
)

/** The celebration, the same in both themes. */
internal val CelebrationColors = MediterraneanLight.copy(
    page = Color(0xFFA5401D),
    line = Color(0xFFB9765C),
    ink = Color(0xFFFFF5DC),
    inkSoft = Color(0xFFFFF5DC),
    number = Color(0xFFFFF5DC),
    accent = Color(0xFFFFF5DC),
    button = Color(0xFFFFF5DC),
    onButton = Aubergine,
)

/** The fixed colours of the rank emblem, the same in both themes. */
internal object RankColors {
    /** Sky and sun, one pair per rank. */
    val SkyAndSun = listOf(
        Color(0xFFF5DD9F) to Color(0xFFCB5E38),
        Color(0xFFEFC778) to Color(0xFFB44826),
        Color(0xFFC3DFD0) to Color(0xFFDD8C3B),
        Color(0xFFEAB692) to Color(0xFF9A3618),
        Color(0xFF297775) to Color(0xFFF1C660),
        Color(0xFF562C43) to Color(0xFFE38C4A),
        Color(0xFF361935) to Color(0xFFF1C660),
    )
    val Mountain = Color(0xFF5C3856)
    val MountainAtDusk = Color(0xFF814257)
    val SnowAndTent = Color(0xFFFDF1CF)
    val TentDoor = Color(0xFF9A3618)
    val Hill = Color(0xFF358781)
    val Ground = Color(0xFF224A43)
    val Tree = Color(0xFF16342F)
    val Eagle = Color(0xFFF5DD9F)
}

/** The disc of each award once it is earned. */
internal object AwardColors {
    val Essentials = Color(0xFF297775)
    val Icons = Color(0xFF9A3618)
    val Series = Color(0xFF224A43)
    val Seasons = Color(0xFFCB5E38)
    val Groups = Color(0xFF5C3856)
    val OldFriends = Color(0xFF835B0E)
    val Shape = Color(0xFFFDF1CF)
}
