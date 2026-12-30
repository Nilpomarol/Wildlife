package com.wildlife.feasibility.ui.album

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.AwardColors
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import kotlin.math.atan2

/** What an award is about. Each one is a section of the page of awards. */
enum class AwardGroup(@StringRes val title: Int, @StringRes val text: Int) {
    Animals(R.string.award_group_animals, R.string.award_group_animals_text),
    Regions(R.string.award_group_regions, R.string.award_group_regions_text),
    Field(R.string.award_group_field, R.string.award_group_field_text),
    Finds(R.string.award_group_finds, R.string.award_group_finds_text),
}

/** The stars of an award. */
const val AWARD_STARS = 3

/**
 * The awards of `docs/ui_architecture.md` §6.6. A new one needs an entry here and its rule in `awards()`.
 *
 * @param text what counts, in one or two sentences.
 * @param unit what the [levels] are a number of.
 * @param levels how many each star needs. Empty for the regions, whose stars are about different things.
 * @param drawing its silhouette in PhyloPic, all of them CC0 or in the public domain. The fox and the
 * stork stand for no species, so their drawings are of the closest relative that has one.
 * @param width how much of the badge it takes.
 */
enum class Award(
    val group: AwardGroup,
    @StringRes val title: Int,
    @StringRes val text: Int,
    @PluralsRes val unit: Int,
    val levels: List<Int>,
    internal val color: Color,
    private val drawing: String?,
    internal val width: Float = 0f,
    /** Its drawing while the silhouette is not on the phone. */
    internal val animals: String = "birds",
) {
    BirdsOfPrey(
        AwardGroup.Animals, R.string.award_prey, R.string.award_prey_text, R.plurals.species_count, listOf(3, 10, 20),
        AwardColors.Clay, "8744819e-6cbb-4acb-9de3-926b7b4afe80/raster/512x337", 0.66f,
    ),
    WaterBirds(
        AwardGroup.Animals, R.string.award_water_birds, R.string.award_water_birds_text, R.plurals.species_count, listOf(5, 15, 40),
        AwardColors.Blue, "a1244226-f2c2-41dc-b113-f1c6545958ce/raster/296x512", 0.62f,
    ),
    Seabirds(
        AwardGroup.Animals, R.string.award_seabirds, R.string.award_seabirds_text, R.plurals.species_count, listOf(3, 8, 20),
        AwardColors.Blue, "18ff6244-3ec9-4750-a29a-aaad7e2f14ad/raster/335x512", 0.56f,
    ),
    LandBirds(
        AwardGroup.Animals, R.string.award_land_birds, R.string.award_land_birds_text, R.plurals.species_count, listOf(10, 30, 75),
        AwardColors.Clay, "b217ad1b-0669-4666-80da-9ddc3c3506e2/raster/345x512", 0.60f,
    ),
    Kingfishers(
        AwardGroup.Animals, R.string.award_kingfishers, R.string.award_kingfishers_text, R.plurals.species_count, listOf(1, 4, 10),
        AwardColors.Teal, "632580ed-9bf0-4e01-b3b6-3cf31fcf417e/raster/468x512", 0.62f,
    ),
    Mammals(
        AwardGroup.Animals, R.string.group_mammals, R.string.award_mammals_text, R.plurals.species_count, listOf(3, 10, 25),
        AwardColors.Ochre, "72f2f997-e474-4caf-bbd5-72fc8dbcc40d/raster/433x512", 0.60f, "mammals",
    ),
    Carnivores(
        AwardGroup.Animals, R.string.award_carnivores, R.string.award_carnivores_text, R.plurals.species_count, listOf(1, 3, 6),
        AwardColors.Clay, "5629fae2-1da6-479d-bfeb-08a59a58121a/raster/512x286", 0.68f, "mammals",
    ),
    Hoofed(
        AwardGroup.Animals, R.string.award_hoofed, R.string.award_hoofed_text, R.plurals.species_count, listOf(1, 3, 8),
        AwardColors.Ochre, "2a070808-0874-409d-81c0-d0c1995e54bb/raster/512x478", 0.58f, "mammals",
    ),
    MarineMammals(
        AwardGroup.Animals, R.string.award_marine, R.string.award_marine_text, R.plurals.species_count, listOf(1, 3, 5),
        AwardColors.Blue, "e03834fe-a585-479b-a334-db8a34312341/raster/512x184", 0.72f, "mammals",
    ),
    Reptiles(
        AwardGroup.Animals, R.string.group_reptiles, R.string.award_reptiles_text, R.plurals.species_count, listOf(3, 8, 15),
        AwardColors.Green, "5346cae2-1543-4aeb-9ef0-7d67005749c3/raster/512x267", 0.68f, "reptiles",
    ),
    Snakes(
        AwardGroup.Animals, R.string.award_snakes, R.string.award_snakes_text, R.plurals.species_count, listOf(1, 3, 6),
        AwardColors.Ochre, "1da15fb6-e1f2-4122-b5ae-dbdaa7ef7525/raster/512x359", 0.64f, "reptiles",
    ),
    Turtles(
        AwardGroup.Animals, R.string.award_turtles, R.string.award_turtles_text, R.plurals.species_count, listOf(1, 2, 3),
        AwardColors.Teal, "5170633b-b867-4c98-acc0-fbb823fc0aaa/raster/512x322", 0.66f, "reptiles",
    ),
    Amphibians(
        AwardGroup.Animals, R.string.group_amphibians, R.string.award_amphibians_text, R.plurals.species_count, listOf(2, 5, 10),
        AwardColors.Green, "103af669-03f2-4337-a02b-c33d7610d7d2/raster/512x451", 0.52f, "amphibians",
    ),
    Fish(
        AwardGroup.Animals, R.string.group_fish, R.string.award_fish_text, R.plurals.species_count, listOf(3, 10, 25),
        AwardColors.Teal, "19759b22-303b-451f-b4d8-eb6873346a26/raster/512x306", 0.66f, "fish",
    ),
    /** One for each region. */
    Region(
        AwardGroup.Regions, R.string.award_group_regions, R.string.award_region_text, R.plurals.species_count, emptyList(), AwardColors.Teal, null,
    ),
    AllYear(
        AwardGroup.Field, R.string.award_all_year, R.string.award_all_year_text, R.plurals.award_months, listOf(4, 8, 12),
        AwardColors.Teal, "092135f1-8faa-4474-89ef-dba54a48c667/raster/512x310", 0.72f,
    ),
    EveryWeek(
        AwardGroup.Field, R.string.award_weeks, R.string.award_weeks_text, R.plurals.award_weeks, listOf(3, 6, 12),
        AwardColors.Clay, "23c700c9-e695-404a-8d0c-146e1fc4bada/raster/512x425", 0.60f, "mammals",
    ),
    OldFriends(
        AwardGroup.Field, R.string.award_old_friends, R.string.award_old_friends_text, R.plurals.award_years, listOf(2, 3, 5),
        AwardColors.Ochre, "3a4cdd72-e553-40ad-838e-3b23037b2010/raster/483x512", 0.56f,
    ),
    FavouriteSpot(
        AwardGroup.Field, R.string.award_spot, R.string.award_spot_text, R.plurals.species_count, listOf(10, 25, 50),
        AwardColors.Clay, "0b51a781-25a1-4831-b2ae-a9b49230812e/raster/512x213", 0.70f, "mammals",
    ),
    NewCorners(
        AwardGroup.Field, R.string.award_corners, R.string.award_corners_text, R.plurals.places_count, listOf(10, 30, 75),
        AwardColors.Blue, "80d26dd5-8ad7-4917-af3a-d204f04c737a/raster/512x260", 0.72f,
    ),
    BigDay(
        AwardGroup.Field, R.string.award_big_day, R.string.award_big_day_text, R.plurals.species_count, listOf(5, 10, 20),
        AwardColors.Green, "2b07a361-5d1b-4bb9-a61e-a7708cf57ecb/raster/508x512", 0.60f, "mammals",
    ),
    GreatYear(
        AwardGroup.Field, R.string.award_great_year, R.string.award_great_year_text, R.plurals.species_count, listOf(10, 40, 100),
        AwardColors.Ochre, "1f3bf322-4ca3-402f-80c9-0260843de5e4/raster/512x374", 0.68f,
    ),
    NightWatch(
        AwardGroup.Field, R.string.award_night, R.string.award_night_text, R.plurals.species_count, listOf(3, 10, 20),
        AwardColors.Purple, "fb007db0-cc86-4215-afdd-18f954244e2f/raster/501x512", 0.60f, "mammals",
    ),
    EarlyBird(
        AwardGroup.Field, R.string.award_early, R.string.award_early_text, R.plurals.species_count, listOf(3, 10, 30),
        AwardColors.Clay, "ec11f62e-ed3e-49bb-bcff-4e47b281d378/raster/512x362", 0.64f,
    ),
    RarelySeen(
        AwardGroup.Finds, R.string.award_rare, R.string.award_rare_text, R.plurals.species_count, listOf(1, 5, 15),
        AwardColors.Purple, "20442a12-596d-4987-a668-509c19a155da/raster/512x402", 0.62f, "mammals",
    ),
    Threatened(
        AwardGroup.Finds, R.string.award_threatened, R.string.award_threatened_text, R.plurals.species_count, listOf(1, 4, 10),
        AwardColors.Clay, "0f140008-ea45-48a8-b868-9235db6fbddb/raster/512x254", 0.70f, "mammals",
    ),
    Confirmed(
        AwardGroup.Finds, R.string.award_confirmed, R.string.award_confirmed_text, R.plurals.sightings, listOf(10, 50, 200),
        AwardColors.Purple, "d7d457c1-4c08-4e7e-9af4-f537020c2775/raster/394x512", 0.58f,
    ),
    Travels(
        AwardGroup.Finds, R.string.award_travels, R.string.award_travels_text, R.plurals.award_regions, listOf(2, 4, 8),
        AwardColors.Teal, "1af25f97-121b-404a-9425-48e73eacb593/raster/512x233", 0.72f,
    ),
    ;

    internal val silhouette = drawing?.let { Silhouette("https://images.phylopic.org/images/$it.png", exact = true) }
}

/**
 * An award with its name, and how far the next star is.
 *
 * @param next how many of how many for that star. Null with all of them.
 * @param detail what that star is about, when they differ.
 * @param regionKey only for the award of a region, which shows its landscape.
 */
@Composable
fun AwardBadge(
    award: Award,
    stars: Int,
    next: Pair<Int, Int>?,
    modifier: Modifier = Modifier,
    detail: String? = null,
    regionKey: String? = null,
    onClick: () -> Unit = {},
) {
    val count = if (next == null) stringResource(R.string.award_complete) else stringResource(R.string.count_of, next.first, next.second)
    val state = stringResource(R.string.award_stars, stars, AWARD_STARS)
    Column(
        modifier
            .clip(AlbumShapes.Card)
            .clickable(onClickLabel = stringResource(R.string.award_open), role = Role.Button, onClick = onClick)
            .semantics { stateDescription = state },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AwardEmblem(award, stars, Modifier.widthIn(max = AlbumDimens.CarouselSmall), regionKey)
        Text(
            if (regionKey == null) stringResource(award.title) else regionName(regionKey),
            Modifier.padding(top = WildlifeSpacing.Micro), style = AlbumTheme.type.button, textAlign = TextAlign.Center,
        )
        if (detail != null) Text(detail, style = AlbumTheme.type.credit, color = AlbumTheme.colors.inkSoft, textAlign = TextAlign.Center)
        Text(count, style = AlbumTheme.type.cardName, color = AlbumTheme.colors.number)
    }
}

/**
 * Only the badge, for a place that already names the award. The edge is gold with all the stars, and
 * without any of them it has no colour. The landscape of a region gets its colours with them.
 *
 * @param from the stars it had. The ones after them are being won.
 * @param newStars their size: 1 on their place, less while they grow and more while they fall on it.
 * @param landscape how many of the layers of a region have their colours, with the last one still getting them.
 */
@Composable
fun AwardEmblem(
    award: Award, stars: Int, modifier: Modifier = Modifier, regionKey: String? = null, from: Int = stars - 1,
    newStars: () -> Float = { 1f }, landscape: IntRange = STAR_LAYERS * stars..STAR_LAYERS * stars, layersDone: () -> Float = { 1f },
) {
    val colors = AlbumTheme.colors
    val won = stars > 0
    val edge = if (stars >= AWARD_STARS) AwardColors.Gold else if (won) AwardColors.Edge else colors.line
    val fill = if (won) award.color else colors.surface
    Box(
        modifier.aspectRatio(1f).drawWithContent {
            inArtUnits(100f) {
                drawPath(BadgeArt.hexagon, fill)
                if (won) drawPath(BadgeArt.hexagon, Light)
            }
            drawContent()
            inArtUnits(100f) {
                // On a light page the cream edge needs one of its own.
                if (won) drawPath(BadgeArt.hexagon, AwardColors.Band, style = Stroke(6.5f, join = StrokeJoin.Round))
                drawPath(BadgeArt.hexagon, edge, style = Stroke(4.5f, join = StrokeJoin.Round))
                if (won && regionKey == null) {
                    scale(0.89f, Offset(50f, 50f)) { drawPath(BadgeArt.hexagon, edge, alpha = 0.6f, style = Stroke(0.9f)) }
                }
                val band = Size(46f, 17f)
                drawRoundRect(AwardColors.Band, Offset(27f, 81.5f), band, CornerRadius(8.5f))
                drawRoundRect(edge, Offset(27f, 81.5f), band, CornerRadius(8.5f), style = Stroke(2f))
                repeat(AWARD_STARS) { i ->
                    star(Offset(37f + 13f * i, 90f), 1.15f, filled = i < stars, size = if (i in from until stars) newStars() else 1f)
                }
            }
        },
    ) {
        if (regionKey != null) {
            Box(Modifier.fillMaxSize().clip(Hexagon)) {
                for (layers in landscape) {
                    RegionPoster(
                        regionKey, layers,
                        Modifier.fillMaxHeight().wrapContentWidth(BiasAlignment.Horizontal(LANDSCAPE_FOCUS[regionKey] ?: 0f), unbounded = true)
                            .aspectRatio(LANDSCAPE_RATIO, matchHeightConstraintsFirst = true)
                            .graphicsLayer {
                                val before = layers - landscape.first
                                alpha = if (before == 0) 1f else (layersDone() * (landscape.last - landscape.first) - before + 1).coerceIn(0f, 1f)
                            },
                        decorative = true,
                    )
                }
            }
        } else {
            SpeciesSilhouette(
                award.silhouette, award.animals, Modifier.fillMaxSize(award.width).align(BiasAlignment(0f, -0.18f)),
                if (won) AwardColors.Shape else colors.ink.copy(alpha = 0.4f),
            )
        }
    }
}

/**
 * An award while it gets better. A new one takes its colours from the middle, the gold of the last star runs
 * around the edge, and the landscape of a region gets its layers one by one before that. Its stars come last.
 *
 * @param from the stars it had.
 * @param change how much of it has changed, from 0 to 1.
 */
@Composable
internal fun ChangingAward(
    award: Award, from: Int, stars: Int, regionKey: String?, change: () -> Float, newStars: () -> Float, modifier: Modifier = Modifier,
) {
    val isRegion = regionKey != null
    // The rest of the change of a region is its edge.
    val layersDone = { (change() / LAYERS_PART).coerceAtMost(1f) }
    val edgeDone = { if (isRegion) ((change() - LAYERS_PART) / (1 - LAYERS_PART)).coerceAtLeast(0f) else change() }
    val edge = remember { PathMeasure().apply { setPath(BadgeArt.hexagon, false) } }
    val gold = stars >= AWARD_STARS
    Box(modifier) {
        AwardEmblem(award, from, Modifier.fillMaxSize(), regionKey, landscape = STAR_LAYERS * from..STAR_LAYERS * stars, layersDone = layersDone)
        AwardEmblem(
            award, stars,
            Modifier.fillMaxSize().drawWithContent {
                val done = edgeDone()
                if (done >= 1f) return@drawWithContent drawContent()
                if (done <= 0f) return@drawWithContent
                val middle = Offset(50f, 50f)
                val tip = edge.getPosition(edge.length * done)
                val unit = size.width / 100f
                val changed = Path().apply {
                    if (gold) {
                        // From the top to the right, as the edge is drawn.
                        val turned = (Math.toDegrees(atan2(tip.y - middle.y, tip.x - middle.x).toDouble()).toFloat() + 450f) % 360f
                        moveTo(middle.x * unit, middle.y * unit)
                        arcTo(Rect(middle * unit, size.width), -90f, turned, forceMoveTo = false)
                        close()
                    } else addOval(Rect(middle * unit, size.width * 0.6f * done))
                }
                clipPath(changed) { this@drawWithContent.drawContent() }
                if (gold) {
                    drawCircle(AwardColors.Gold, 7f * unit, tip * unit, alpha = 0.35f)
                    drawCircle(Color.White, 3f * unit, tip * unit)
                }
            },
            regionKey, from, newStars,
        )
    }
}

/** How many layers of its landscape a region gets with each star. */
private const val STAR_LAYERS = 2
private const val LAYERS_PART = 0.6f

/** One star of an award, for a list of what each of them needs. */
@Composable
internal fun AwardStar(won: Boolean, modifier: Modifier = Modifier) {
    val outline = AlbumTheme.colors.inkSoft
    val filled = AlbumTheme.colors.number
    Canvas(modifier) { inArtUnits(12f) { star(Offset(6f, 6.2f), 1.1f, won, filled = filled, outline = outline) } }
}

private fun DrawScope.star(
    at: Offset, scale: Float, filled: Boolean, size: Float,
) {
    if (!filled || size != 1f) star(at, scale, false, AwardColors.Gold, AwardColors.StarToCome)
    if (filled && size > 0f) star(at, scale * size, true, AwardColors.Gold.copy(alpha = 1 / size.coerceAtLeast(1f)), AwardColors.StarToCome)
}

private fun DrawScope.star(at: Offset, scale: Float, won: Boolean, filled: Color, outline: Color) = withTransform({
    translate(at.x, at.y)
    scale(scale, scale, Offset.Zero)
}) {
    if (won) drawPath(BadgeArt.star, filled) else drawPath(BadgeArt.star, outline, style = Stroke(0.9f, join = StrokeJoin.Round))
}

private object BadgeArt {
    val hexagon = artPath("M50 5L89 27.5V72.5L50 95L11 72.5V27.5Z")
    val star = artPath("M0-5 1.5-1.6 5-1.5 2.3.8 3.1 4.4 0 2.4-3.1 4.4-2.3.8-5-1.5-1.5-1.6Z")
}

private val Hexagon = GenericShape { size, _ ->
    addPath(Path().apply {
        addPath(BadgeArt.hexagon)
        transform(Matrix().apply { scale(size.width / 100f, size.height / 100f) })
    })
}

/** From above, so that the badge is not flat. */
private val Light = Brush.radialGradient(
    listOf(Color.White.copy(alpha = 0.24f), Color.Black.copy(alpha = 0.24f)), center = Offset(50f, 30f), radius = 62f,
)
