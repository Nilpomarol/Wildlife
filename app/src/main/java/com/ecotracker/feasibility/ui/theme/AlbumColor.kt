package com.wildlife.feasibility.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * The Àlbum colours by role, from `docs/style.md` §3. A component asks for a role such as [page]
 * or [number] and never checks which region or theme it is in.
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
    /** Bars, filled marks and the selected filter. Not small text. */
    val accent: Color,

    // Something the user has: a cream card in both themes.
    val card: Color,
    val onCard: Color,
    val onCardSoft: Color,
    val cardNumber: Color,
    val cardRule: Color,
    /** Part of the frame of an Icon, and its dashed edge while it is to find. */
    val iconFrame: Color,
    /** Text and lines on that colour. */
    val onIconFrame: Color,
    /** Part of the frame of an Essential, as the one of an Icon. */
    val essentialFrame: Color,

    val button: Color,
    val onButton: Color,
    val nav: Color,
    val navIdle: Color,
    val navActive: Color,

    val silhouette: Color,
    val map: MapColors,
    /** From a few to many, behind a number: `ink` on the first two and `onButton` on the others. */
    val heat: List<Color>,
    /** Different things in one chart, in this order, also around a ring. Always with their names. */
    val chart: List<Color>,
    /** The parts of a landscape that are still to come. */
    val toCome: Tones,
    /** What iNaturalist says of a sighting: research grade, needs ID and casual. */
    val confirmed: StateColors,
    val waiting: StateColors,
    val casual: StateColors,
    /** What failed, and what deletes something. Its ink can also be read on the page. */
    val problem: StateColors,
) {
    /** The edge of anything still to come, and nothing else. */
    val dash: Color get() = ink.copy(alpha = 0.62f)

    /** The same edge on the large card of a species page. */
    val dashLarge: Color get() = ink.copy(alpha = 0.70f)
}

/** Pale, so that what the user has on a map is what stands out. The same on every page: `docs/style.md` §3.4. */
@Immutable
data class MapColors(
    val land: Color,
    val sea: Color,
    /** Rivers, lakes and their names. */
    val water: Color,
    val waterText: Color,
    val forest: Color,
    val grass: Color,
    val sand: Color,
    val rock: Color,
    val wetland: Color,
    val town: Color,
    val road: Color,
    val border: Color,
    /** The edge of a park, and more transparent inside it. */
    val park: Color,
    val parkText: Color,
    val ink: Color,
    val inkSoft: Color,
    /** Around a name, so that it can be read on anything. */
    val halo: Color,
    /** A region by the species found in it: from 1, 25, 100 and 250. Never gold or clay, which are for its lists. */
    val found: List<Color>,
    /** Where other people see a species, in five steps from a few to many. */
    val seen: List<Color>,
    /** A place of the user, and its edge. */
    val own: Color,
    val ownEdge: Color,
)

/** A state, always with its icon and its name: [ink] on [fill]. */
@Immutable
data class StateColors(val ink: Color, val fill: Color)

/** What takes the place of the colours of a picture, by how light they are. */
@Immutable
data class Tones(val dark: Color, val light: Color)

/** Colours that are the same on every page and in both themes. */
object AlbumFixedColors {
    val Camera = Color(0xFFC14C25)
    /** Text on it. */
    val OnStrong = Color(0xFFFFF5DC)
    /** The places of the user on a map that also has the ones of other people. */
    val MarkInk = Color(0xFF3A1838)
    val MarkStar = Color(0xFFF8C64E)
    /** Where the phone is, in the blue that every map has for it. */
    val Phone = Color(0xFF1F6FD0)
    /** The leaves of each level of rarity, and its name in [OnStrong] on it. Far from the gold of an Icon and the clay of an Essential. */
    val Uncommon = Color(0xFF24756A)
    val Rare = Color(0xFF2F6FC4)
    val VeryRare = Color(0xFF8A3FB5)
    /** Behind a bottom sheet. */
    val Scrim = Color(0xB3200D21)
}

private val Aubergine = Color(0xFF3A1838)
/** The same purple behind other things: the bar and a finished page. */
private val DeepAubergine = Color(0xFF2B102A)
private val Gold = Color(0xFFF8C64E)
private val Cream = Color(0xFFFFEABD)
private val DarkOnGold = Color(0xFF2A142C)

/** The region keys referenced in UI copy, colours and landscapes. */
object AlbumRegions {
    const val MEDITERRANEAN = "mediterranean_europe"
    const val EAST_AFRICA = "east_africa"
    const val CARIBBEAN = "caribbean"
    const val TEMPERATE_EUROPE = "temperate_europe"
    const val BOREAL_EUROPE = "boreal_europe"
    const val EASTERN_EUROPE_STEPPE = "eastern_europe_steppe"
    const val SIBERIA_BOREAL_ASIA = "siberia_boreal_asia"
    const val MAGHREB_SAHARA = "maghreb_sahara"
    const val SAHEL = "sahel"
    const val WEST_CENTRAL_TROPICAL_AFRICA = "west_central_tropical_africa"
    const val SOUTHERN_AFRICA = "southern_africa"
    const val TEMPERATE_EAST_ASIA = "temperate_east_asia"
    const val NORTH_AMERICA = "temperate_boreal_north_america"
}

/** Screens of no region, and regions without colours yet, use the Mediterranean set. */
fun albumColors(regionKey: String?, dark: Boolean): AlbumColors = when (regionKey) {
    AlbumRegions.EAST_AFRICA -> if (dark) EastAfricaDark else EastAfricaLight
    AlbumRegions.CARIBBEAN -> if (dark) CaribbeanDark else CaribbeanLight
    AlbumRegions.TEMPERATE_EUROPE -> if (dark) TemperateEuropeDark else TemperateEuropeLight
    AlbumRegions.BOREAL_EUROPE -> if (dark) BorealEuropeDark else BorealEuropeLight
    AlbumRegions.EASTERN_EUROPE_STEPPE -> if (dark) EasternEuropeSteppeDark else EasternEuropeSteppeLight
    AlbumRegions.SIBERIA_BOREAL_ASIA -> if (dark) SiberiaBorealAsiaDark else SiberiaBorealAsiaLight
    AlbumRegions.MAGHREB_SAHARA -> if (dark) MaghrebSaharaDark else MaghrebSaharaLight
    AlbumRegions.SAHEL -> if (dark) SahelDark else SahelLight
    AlbumRegions.WEST_CENTRAL_TROPICAL_AFRICA -> if (dark) WestCentralTropicalAfricaDark else WestCentralTropicalAfricaLight
    AlbumRegions.SOUTHERN_AFRICA -> if (dark) SouthernAfricaDark else SouthernAfricaLight
    AlbumRegions.TEMPERATE_EAST_ASIA -> if (dark) TemperateEastAsiaDark else TemperateEastAsiaLight
    AlbumRegions.NORTH_AMERICA -> if (dark) NorthAmericaDark else NorthAmericaLight
    else -> if (dark) MediterraneanDark else MediterraneanLight
}

private val MediterraneanLight = AlbumColors(
    page = Color(0xFFEFD9A4),
    surface = Color(0xFFFBF3E0),
    slot = Color(0xFFE5CB8E),
    line = Color(0xFFCDB073),
    ink = Aubergine,
    inkSoft = Color(0xFF5B3056),
    number = Color(0xFF6E2A12),
    accent = Color(0xFFA03A17),
    card = Color(0xFFFFFBF2),
    onCard = Aubergine,
    onCardSoft = Color(0xFF61365A),
    cardNumber = Color(0xFF8A3518),
    cardRule = Color(0xFFEFDCB4),
    iconFrame = Color(0xFFD99A1C),
    onIconFrame = Aubergine,
    essentialFrame = Color(0xFFB5482A),
    button = Color(0xFF451C43),
    onButton = Color(0xFFFFF5DC),
    nav = DeepAubergine,
    navIdle = Color(0xFFD9B9C4),
    navActive = Cream,
    silhouette = Aubergine,
    map = MapColors(
        land = Color(0xFFFBF1D9),
        sea = Color(0xFFB9D6CF),
        water = Color(0xFF9CC6BF),
        waterText = Color(0xFF3F7570),
        forest = Color(0xFFCFDDB0),
        grass = Color(0xFFE9E8BF),
        sand = Color(0xFFF3DDA6),
        rock = Color(0xFFE9DDC6),
        wetland = Color(0xFFC5DDCB),
        town = Color(0xFFEFDDBB),
        road = Color(0xFFE2C99C),
        border = Color(0xFFB08E62),
        park = Color(0xFF5F8A4B),
        parkText = Color(0xFF446B33),
        ink = Aubergine,
        inkSoft = Color(0xFF6B4A5E),
        halo = Color(0xFFFBF4E2),
        found = listOf(Color(0xFFDCC8E6), Color(0xFFB796CE), Color(0xFF8A5CAB), Color(0xFF532C75)),
        seen = listOf(Color(0xFFF2BC94), Color(0xFFE3894E), Color(0xFFC75524), Color(0xFF93301A), Color(0xFF571408)),
        own = Color(0xFFD9512B),
        ownEdge = Color(0xFFFFFBF0),
    ),
    confirmed = StateColors(Color(0xFF3B6200), Color(0xFFDDEBB5)),
    waiting = StateColors(Color(0xFF6E4C00), Color(0xFFFFE29A)),
    casual = StateColors(Color(0xFF564B58), Color(0xFFE3DAE0)),
    problem = StateColors(Color(0xFF9A1B1E), Color(0xFFF9D3C8)),
    heat = listOf(Color(0xFFF3DFBD), Color(0xFFDFAB87), Color(0xFF9F4A2A), Color(0xFF5F2814)),
    chart = listOf(Color(0xFFA03A17), Color(0xFF2A78B0), Color(0xFFC48A00), Color(0xFF7A3E9E), Color(0xFF7C9E2C)),
    toCome = Tones(Color(0xFFB7A3A4), Color(0xFFF6EAD2)),
)

private val MediterraneanDark = MediterraneanLight.copy(
    page = Color(0xFF1C111F),
    surface = Color(0xFF30202F),
    slot = Color(0xFF291B2B),
    line = Color(0xFF46314A),
    ink = Color(0xFFF7E6C4),
    inkSoft = Color(0xFFD3BBA9),
    number = Color(0xFFE2BA62),
    accent = Color(0xFFE2BA62),
    card = Color(0xFFEFE2C8),
    cardRule = Color(0xFFE0CAA0),
    iconFrame = Gold,
    button = Color(0xFFE2BA62),
    onButton = Color(0xFF261829),
    nav = Color(0xFF2A1B2C),
    navIdle = Color(0xFFCFAEA2),
    navActive = Color(0xFFF7E6C4),
    silhouette = Color(0xFFC9986F),
    map = MapColors(
        land = Color(0xFF2A2230),
        sea = Color(0xFF2F6A7C),
        water = Color(0xFF2F6A7C),
        waterText = Color(0xFFD6EEF0),
        forest = Color(0xFF26382D),
        grass = Color(0xFF312E33),
        sand = Color(0xFF453A32),
        rock = Color(0xFF3D3340),
        wetland = Color(0xFF264047),
        town = Color(0xFF43364A),
        road = Color(0xFF5A4A60),
        border = Color(0xFF2F6A7C),
        park = Color(0xFF4F8A5E),
        parkText = Color(0xFFA6D6AA),
        ink = Color(0xFFFFF0D6),
        inkSoft = Color(0xFFE3CDBB),
        halo = Color(0xFF1E1823),
        found = listOf(Color(0xFF54407A), Color(0xFF7D5DB0), Color(0xFFAC8EDC), Color(0xFFE0D0FB)),
        seen = listOf(Color(0xFF8A4336), Color(0xFFC4602F), Color(0xFFF0903E), Color(0xFFFFC75F), Color(0xFFFFF6C8)),
        own = Color(0xFFFF7A4D),
        ownEdge = Color(0xFFFFFBF0),
    ),
    confirmed = StateColors(Color(0xFFB4DB72), Color(0xFF34421F)),
    waiting = StateColors(Color(0xFFF6C95A), Color(0xFF4D3A17)),
    casual = StateColors(Color(0xFFCFC4CF), Color(0xFF443847)),
    problem = StateColors(Color(0xFFFFA79A), Color(0xFF58221F)),
    heat = listOf(Color(0xFF5D3340), Color(0xFF8A4A35), Color(0xFFD99440), Color(0xFFFBD77C)),
    chart = listOf(Color(0xFFC44E2A), Color(0xFF4AA3D0), Color(0xFFBF8F1E), Color(0xFF9A5CC4), Color(0xFF84AE3A)),
    toCome = Tones(Color(0xFF1C1624), Color(0xFF7D6C8A)),
)

private val EastAfricaLight = MediterraneanLight.copy(
    page = Color(0xFFE8C9B1),
    slot = Color(0xFFDDB99E),
    line = Color(0xFFC5A189),
    inkSoft = Color(0xFF54294F),
    number = Color(0xFF6E2A12),
    accent = Color(0xFF84351A),
)

private val EastAfricaDark = MediterraneanDark.copy(
    page = Color(0xFF21130F),
    surface = Color(0xFF38231B),
    slot = Color(0xFF2F1E18),
    line = Color(0xFF523829),
)

private val CaribbeanLight = MediterraneanLight.copy(
    page = Color(0xFFC3D9CF),
    slot = Color(0xFFB3CDC1),
    line = Color(0xFF97B5A8),
    inkSoft = Color(0xFF4F2A4B),
    number = Color(0xFF6E2A12),
    accent = Color(0xFF8E3B1D),
)

private val CaribbeanDark = MediterraneanDark.copy(
    page = Color(0xFF0F1D1E),
    surface = Color(0xFF1D3332),
    slot = Color(0xFF182B2A),
    line = Color(0xFF2F4B48),
)

private val TemperateEuropeLight = MediterraneanLight.copy(
    page = Color(0xFFD5D8B2),
    slot = Color(0xFFC6CB9F),
    line = Color(0xFFAAB183),
    inkSoft = Color(0xFF4F2A4B),
    number = Color(0xFF6E2A12),
    accent = Color(0xFF8E3B1D),
)

private val TemperateEuropeDark = MediterraneanDark.copy(
    page = Color(0xFF171B0F),
    surface = Color(0xFF2B311D),
    slot = Color(0xFF242A18),
    line = Color(0xFF434B2D),
)

private val BorealEuropeLight = MediterraneanLight.copy(
    page = Color(0xFFCBDFE9),
    slot = Color(0xFFB6CDDD),
    line = Color(0xFF8FA7C2),
    inkSoft = Color(0xFF354D64),
    number = Color(0xFF723018),
    accent = Color(0xFF8C371B),
)

private val BorealEuropeDark = MediterraneanDark.copy(
    page = Color(0xFF101E2B),
    surface = Color(0xFF1C3445),
    slot = Color(0xFF172B3B),
    line = Color(0xFF355368),
)

private val EasternEuropeSteppeLight = MediterraneanLight.copy(
    page = Color(0xFFF5EACF),
    slot = Color(0xFFE8D8AE),
    line = Color(0xFFBFA671),
    inkSoft = Color(0xFF49472C),
    number = Color(0xFF6C311F),
    accent = Color(0xFF8E321A),
)

private val EasternEuropeSteppeDark = MediterraneanDark.copy(
    page = Color(0xFF132427),
    surface = Color(0xFF233A39),
    slot = Color(0xFF1A2F30),
    line = Color(0xFF49645A),
)

private val SiberiaBorealAsiaLight = MediterraneanLight.copy(
    page = Color(0xFFD2DEED),
    slot = Color(0xFFBFCFE4),
    line = Color(0xFF98B0CE),
    inkSoft = Color(0xFF394766),
    number = Color(0xFF712B18),
    accent = Color(0xFF913518),
)

private val SiberiaBorealAsiaDark = MediterraneanDark.copy(
    page = Color(0xFF101D33),
    surface = Color(0xFF223553),
    slot = Color(0xFF1A2944),
    line = Color(0xFF425E80),
)

private val MaghrebSaharaLight = MediterraneanLight.copy(
    page = Color(0xFFF8E5C8),
    slot = Color(0xFFF0D1AD),
    line = Color(0xFFC89472),
    inkSoft = Color(0xFF60404A),
    number = Color(0xFF792E22),
    accent = Color(0xFF913317),
)

private val MaghrebSaharaDark = MediterraneanDark.copy(
    page = Color(0xFF24182C),
    surface = Color(0xFF3A2339),
    slot = Color(0xFF301D32),
    line = Color(0xFF71435A),
)

private val SahelLight = MediterraneanLight.copy(
    page = Color(0xFFF6E9CE),
    slot = Color(0xFFEAD5AD),
    line = Color(0xFFBF9365),
    inkSoft = Color(0xFF50403B),
    number = Color(0xFF712A1C),
    accent = Color(0xFF913A16),
)

private val SahelDark = MediterraneanDark.copy(
    page = Color(0xFF171A2A),
    surface = Color(0xFF283044),
    slot = Color(0xFF212637),
    line = Color(0xFF516578),
)

private val WestCentralTropicalAfricaLight = MediterraneanLight.copy(
    page = Color(0xFFE2EBD4),
    slot = Color(0xFFCDDDBF),
    line = Color(0xFF8BAB83),
    inkSoft = Color(0xFF314D40),
    number = Color(0xFF723318),
    accent = Color(0xFF8B3216),
)

private val WestCentralTropicalAfricaDark = MediterraneanDark.copy(
    page = Color(0xFF0B2029),
    surface = Color(0xFF16353B),
    slot = Color(0xFF0F2B32),
    line = Color(0xFF3D6764),
)

private val SouthernAfricaLight = MediterraneanLight.copy(
    page = Color(0xFFD8CADD),
    slot = Color(0xFFCABACF),
    line = Color(0xFFAF9CB7),
    inkSoft = Color(0xFF4F2A4B),
    number = Color(0xFF6E2A12),
    accent = Color(0xFF8E3B1D),
)

private val SouthernAfricaDark = MediterraneanDark.copy(
    page = Color(0xFF14142A),
    surface = Color(0xFF262745),
    slot = Color(0xFF1F2039),
    line = Color(0xFF3C3E62),
)

private val TemperateEastAsiaLight = MediterraneanLight.copy(
    page = Color(0xFFE8CCD0),
    slot = Color(0xFFDCBAC0),
    line = Color(0xFFC49CA4),
    inkSoft = Color(0xFF4F2A4B),
    number = Color(0xFF6E2A12),
    accent = Color(0xFF8E3B1D),
)

private val TemperateEastAsiaDark = MediterraneanDark.copy(
    page = Color(0xFF23131A),
    surface = Color(0xFF3A212B),
    slot = Color(0xFF301B24),
    line = Color(0xFF543341),
)

private val NorthAmericaLight = MediterraneanLight.copy(
    page = Color(0xFFCCDDE8),
    slot = Color(0xFFB9D0DE),
    line = Color(0xFF8DAABD),
)

private val NorthAmericaDark = MediterraneanDark.copy(
    page = Color(0xFF142330),
    surface = Color(0xFF23394A),
    slot = Color(0xFF1B2F3F),
    line = Color(0xFF3C566A),
)

/** A finished page of Essentials or Icons. */
internal fun AlbumColors.completedPage(dark: Boolean) = copy(
    page = if (dark) Color(0xFF120613) else DeepAubergine,
    ink = Cream,
    inkSoft = Color(0xFFE2C4AE),
    number = Gold,
    accent = Gold,
    iconFrame = Gold,
)

/** The green of iNaturalist, for its bird. */
internal val INaturalistGreen = Color(0xFF74AC00)

/** The celebrations are the same in both themes: a deep tone of the colour of the region. */
internal fun celebrationColors(regionKey: String?): AlbumColors = when (regionKey) {
    AlbumRegions.EAST_AFRICA -> onDeep(page = Color(0xFF7A3520), light = Color(0xFF934730), panel = Color(0xFF4F1E10))
    AlbumRegions.CARIBBEAN -> onDeep(page = Color(0xFF1F5A54), light = Color(0xFF2F7068), panel = Color(0xFF123C37))
    AlbumRegions.TEMPERATE_EUROPE -> onDeep(page = Color(0xFF4C5A24), light = Color(0xFF606F33), panel = Color(0xFF2E3812))
    AlbumRegions.BOREAL_EUROPE -> onDeep(page = Color(0xFF1F5061), light = Color(0xFF286D78), panel = Color(0xFF142F48))
    AlbumRegions.EASTERN_EUROPE_STEPPE -> onDeep(page = Color(0xFF245558), light = Color(0xFF48786C), panel = Color(0xFF1B3336))
    AlbumRegions.SIBERIA_BOREAL_ASIA -> onDeep(page = Color(0xFF295179), light = Color(0xFF386E95), panel = Color(0xFF162F50))
    AlbumRegions.MAGHREB_SAHARA -> onDeep(page = Color(0xFF81384B), light = Color(0xFFBD593C), panel = Color(0xFF47233B))
    AlbumRegions.SAHEL -> onDeep(page = Color(0xFF215264), light = Color(0xFF347980), panel = Color(0xFF222B41))
    AlbumRegions.WEST_CENTRAL_TROPICAL_AFRICA -> onDeep(page = Color(0xFF195952), light = Color(0xFF368570), panel = Color(0xFF122F38))
    AlbumRegions.SOUTHERN_AFRICA -> onDeep(page = Color(0xFF4A3A6E), light = Color(0xFF5F4E86), panel = Color(0xFF2E2249))
    AlbumRegions.TEMPERATE_EAST_ASIA -> onDeep(page = Color(0xFF732D3D), light = Color(0xFF8B4051), panel = Color(0xFF4A1925))
    AlbumRegions.NORTH_AMERICA -> onDeep(page = Color(0xFF234A60), light = Color(0xFF396179), panel = Color(0xFF172F40))
    else -> onDeep(page = Color(0xFF74501A), light = Color(0xFF8F6828), panel = Color(0xFF4A300A))
}

/** A new rank, at night in every region. */
internal val NewRankColors = onDeep(page = Color(0xFF3A1838), light = Color(0xFF5A2B53), panel = Color(0xFF220A21))

/** The page of an award has its [color], darker so that the badge stands out. */
internal fun awardColors(color: Color) =
    onDeep(page = lerp(color, Color.Black, 0.55f), light = lerp(color, Color.Black, 0.25f), panel = lerp(color, Color.Black, 0.72f))

/** @param light around the picture. */
private fun onDeep(page: Color, light: Color, panel: Color) = MediterraneanLight.copy(
    page = page,
    surface = panel,
    slot = light,
    line = light,
    ink = Color(0xFFFFF5DC),
    inkSoft = Color(0xFFF3E0C0),
    number = Gold,
    accent = Gold,
    iconFrame = Gold,
    button = Color(0xFFFFF5DC),
    onButton = Aubergine,
)

/** The Essentials or the Icons of a region, all found: the only gold page. */
internal val ListCompleteColors = MediterraneanLight.copy(
    page = Color(0xFFE2B049),
    surface = Color(0xFFF6DDA2),
    slot = Color(0xFFF0C767),
    line = Color(0xFFC08E2C),
    inkSoft = Color(0xFF4C2248),
    number = Color(0xFF5E230D),
    accent = Color(0xFF8A3518),
    iconFrame = Color(0xFF8A5A00),
    onIconFrame = AlbumFixedColors.OnStrong,
)

/** What changes in the emblem from one rank to the next: its field, its edge and the dark of its drawing. */
internal class RankTones(val field: Color, val edge: Color, val shade: Color)

/** The fixed colours of the rank emblem, the same in both themes. */
internal object RankColors {
    /** In the order of the ranks. The metals only go up: bronze, silver, gold and the bright gold of the last one. */
    val Tones = listOf(
        RankTones(Color(0xFF363A38), Color(0xFF9A9482), Color(0xFF242829)),
        RankTones(Color(0xFF263E32), Color(0xFF8FB059), Color(0xFF192F2D)),
        RankTones(Color(0xFF194143), Color(0xFF4E9E86), Color(0xFF122E35)),
        RankTones(Color(0xFF5E302A), Color(0xFFC0763C), Color(0xFF3A2130)),
        RankTones(Color(0xFF2F3E55), Color(0xFFC6CFD4), Color(0xFF1E263E)),
        RankTones(Color(0xFF314734), Color(0xFFCFA53E), Color(0xFF193335)),
        RankTones(Color(0xFF45233F), Color(0xFFF2CB57), Color(0xFF2B132A)),
    )
    val Cream = Color(0xFFFCE9BD)
    val Amber = Color(0xFFF9C568)
    /** The laurel, the star and the rays. */
    val Laurel = Color(0xFFF7DBA2)
    /** The golden eagle: its head, its paler nape and its beak. */
    val Eagle = Color(0xFFB06F38)
    val EagleNape = Color(0xFFE3AC5C)
    val EagleBeak = Color(0xFFB9C4C8)
}

/** The badge of an award once it has a star: its field, and what is the same on all of them. */
internal object AwardColors {
    val Clay = Color(0xFFA5452A)
    val Blue = Color(0xFF2C6E8F)
    val Green = Color(0xFF3E6B45)
    val Ochre = Color(0xFFB9762B)
    val Purple = Color(0xFF7A3E63)
    val Teal = Color(0xFF2A7472)
    val Shape = Color(0xFFFFF9EA)
    val Edge = Color(0xFFF7E6C4)
    val Gold = Color(0xFFF8C64E)
    /** Behind the stars. */
    val Band = Color(0xFF1C111F)
    val StarToCome = Color(0xFF8D7488)
}
