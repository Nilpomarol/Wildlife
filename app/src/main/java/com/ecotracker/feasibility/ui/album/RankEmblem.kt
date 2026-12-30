package com.wildlife.feasibility.ui.album

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.game.RANK_STEPS
import com.wildlife.feasibility.game.RankStep
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.RankColors
import com.wildlife.feasibility.ui.theme.RankTones
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/** The ranks in order. [key] is the level key of the progression rules. */
enum class Rank(val key: String, @StringRes val title: Int) {
    Tourist("tourist", R.string.rank_tourist),
    Explorer("explorer", R.string.rank_explorer),
    Naturalist("naturalist", R.string.rank_naturalist),
    Tracker("tracker", R.string.rank_tracker),
    FieldRanger("field_ranger", R.string.rank_field_ranger),
    MasterRanger("master_ranger", R.string.rank_master_ranger),
    LegendaryRanger("legendary_ranger", R.string.rank_legendary_ranger),
    ;

    /** The last rank has only one level. */
    val levels: Int get() = if (this == entries.last()) 1 else RANK_STEPS

    companion object {
        fun of(levelKey: String): Rank = entries.firstOrNull { it.key == levelKey } ?: Tourist
    }
}

/** A rank and which of its levels, from 1: "Tracker II". */
@Immutable
data class RankLevel(val rank: Rank, val level: Int = 1) : Comparable<RankLevel> {
    override fun compareTo(other: RankLevel) = compareValuesBy(this, other, RankLevel::rank, RankLevel::level)

    val numeral: String get() = NUMERALS[level - 1]

    companion object {
        fun of(step: RankStep) = RankLevel(Rank.of(step.level.key), step.step)
    }
}

/** As it is written: "Tracker II". */
@Composable
fun RankLevel.title(): String = stringResource(rank.title).let { if (rank.levels == 1) it else "$it $numeral" }

/** As it is said, because a screen reader spells the numerals: "Tracker, level 2". */
@Composable
fun RankLevel.spoken(): String =
    stringResource(rank.title).let { if (rank.levels == 1) it else stringResource(R.string.rank_level, it, level) }

private val NUMERALS = listOf("I", "II", "III")

/**
 * A round emblem with a drawing for each rank. Its frame says the level: plain, with a laurel, and with
 * the laurel, a star and an inner ring. The last rank also has rays.
 *
 * @param progress the way towards the next level, from 0 to 1, drawn as a ring. Null for no ring.
 * @param reached false for a rank still to come, which is grey.
 */
@Composable
fun RankEmblem(
    rank: RankLevel,
    modifier: Modifier = Modifier,
    progress: Float? = null,
    reached: Boolean = true,
) {
    val title = rank.spoken()
    val description = if (reached) title else stringResource(R.string.rank_not_reached, title)
    val line = AlbumTheme.colors.line
    val accent = AlbumTheme.colors.accent
    Canvas(
        modifier
            .aspectRatio(1f)
            .graphicsLayer {
                alpha = if (reached) 1f else 0.3f
                compositingStrategy = if (reached) CompositingStrategy.Auto else CompositingStrategy.Offscreen
            }
            .semantics { contentDescription = description },
    ) {
        inArtUnits(100f) {
            withTransform({
                translate(50f, 50f)
                val size = (if (progress == null) 49f else 41f) / RankArt.RADIUS
                scale(size, size, pivot = Offset.Zero)
            }) { drawEmblem(rank) { if (reached) it else it.grey() } }
            if (progress != null) {
                drawCircle(line, radius = 46.5f, center = Offset(50f, 50f), style = Stroke(5f))
                if (progress > 0f) {
                    drawArc(
                        accent,
                        startAngle = -90f,
                        sweepAngle = 360f * progress.coerceIn(0.02f, 1f),
                        useCenter = false,
                        topLeft = Offset(3.5f, 3.5f),
                        size = Size(93f, 93f),
                        style = Stroke(5f, cap = StrokeCap.Round),
                    )
                }
            }
        }
    }
}

/**
 * Something about the data that the user may want to know, such as its age. It is a mark on the emblem
 * and a sentence in the profile.
 *
 * @param why the page about the data explains it.
 */
@Immutable
class Notice(val icon: ImageVector, val text: String, val why: Boolean = false)

/** The emblem on the main pages. It opens the profile, which has no place in the bar. */
@Composable
fun RankButton(rank: RankLevel, progress: Float, onProfile: () -> Unit, modifier: Modifier = Modifier, notice: Notice? = null) {
    val colors = AlbumTheme.colors
    val label = stringResource(R.string.open_card, rank.spoken()) + notice?.let { ". ${it.text}" }.orEmpty()
    Box(modifier.padding(WildlifeSpacing.Small)) {
        Box(
            Modifier
                .size(EMBLEM)
                .background(colors.card, CircleShape)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onProfile)
                .padding(3.dp)
                .clearAndSetSemantics { contentDescription = label },
        ) { RankEmblem(rank, Modifier.fillMaxSize(), progress) }
        if (notice != null) {
            Icon(
                notice.icon, null,
                Modifier.align(Alignment.BottomEnd).background(colors.button, CircleShape)
                    .border(AlbumDimens.Outline, colors.page, CircleShape).size(24.dp).padding(5.dp),
                tint = colors.onButton,
            )
        }
    }
}

/** The name of a main page, with the emblem at its right. */
@Composable
internal fun MainPageTitle(title: String, rank: RankLevel, progress: Float, onProfile: () -> Unit, notice: Notice? = null) =
    PageTitle(title, after = { RankButton(rank, progress, onProfile, notice = notice) })

internal val EMBLEM = 56.dp

/** Around its middle, with [RankArt.RADIUS] to the edge. */
private fun DrawScope.drawEmblem(rank: RankLevel, tone: (Color) -> Color) {
    val tones = RankColors.Tones[rank.rank.ordinal]
    val last = rank.rank.levels == 1
    val middle = Offset.Zero
    drawCircle(tone(tones.shade), RankArt.RADIUS, middle)
    drawCircle(tone(tones.edge), 94f, middle, style = Stroke(6f))
    drawCircle(tone(tones.field), 89f, middle)
    if (last || rank.level == RANK_STEPS) {
        drawCircle(tone(tones.edge), 83f, middle, style = Stroke(2f))
        drawPath(RankArt.star, tone(RankColors.Laurel))
    }
    if (last || rank.level > 1) drawPath(RankArt.laurel, tone(RankColors.Laurel))
    if (last) drawPath(RankArt.rays, tone(RankColors.Laurel))
    for (piece in RankArt.drawings.getValue(rank.rank)) {
        drawPath(piece.path, tone(piece.color), style = if (piece.line == 0f) Fill else Stroke(piece.line, cap = StrokeCap.Round))
    }
}

/** The same lightness without the colour. */
private fun Color.grey(): Color {
    val value = luminance().pow(1 / 2.2f)
    return Color(value, value, value)
}

/** @param line how thick it is when only its line is drawn. */
private class Piece(val path: Path, val color: Color, val line: Float = 0f)

/** The owner's drawings of December 2026. Each one has 0, 0 in its middle. */
private object RankArt {
    const val RADIUS = 98f

    /** Six leaves on each side, without meeting at the bottom, where the star goes. */
    val laurel = Path().apply {
        val leaf = artPath("M-8 0Q-5-7 8-6Q6-1-8 0ZM-8 0Q-5 7 8 6Q6 1-8 0Z", y = 82f)
        repeat(6) { i ->
            val side = leaf.turned(-61f + 9f * i)
            addPath(side)
            addPath(side.mirrored())
        }
    }
    val star = artPath("M0-12Q2-2 10 0Q2 2 0 12Q-2 2-10 0Q-2-2 0-12Z", y = 81f, scaleX = 0.78f)
    val rays = Path().apply {
        val ray = artPath("M-2-86L0-71 2-86Z")
        repeat(13) { addPath(ray.turned(-72f + 12f * it)) }
    }

    val drawings: Map<Rank, List<Piece>> = Rank.entries.associateWith { rank ->
        val tones = RankColors.Tones[rank.ordinal]
        when (rank) {
            Rank.Tourist -> binoculars(tones)
            Rank.Explorer -> compass(tones)
            Rank.Naturalist -> swallow(tones)
            Rank.Tracker -> paw()
            Rank.FieldRanger -> owl(tones)
            Rank.MasterRanger -> stag(tones)
            Rank.LegendaryRanger -> eagle(tones)
        }
    }

    private fun binoculars(tones: RankTones): List<Piece> {
        val at = Placed(y = 1f, scale = 0.93f)
        return listOf(
            Piece(at.path("M-28-27H28V17H-28Z"), tones.edge),
            Piece(at.both("M15-44L37-44Q40-44 40-40V-33L14-33ZM13-29H44L64 11 6 22 9-21Z"), RankColors.Cream),
            Piece(at.both(circle(35f, 21f, 32f)), tones.field),
            Piece(at.both(circle(35f, 21f, 28f)), RankColors.Cream),
            Piece(at.both(circle(35f, 21f, 20f)), tones.field),
            Piece(at.both("M23 22Q23 10 36 9"), RankColors.Cream, line = 4.6f),
            Piece(at.path(circle(0f, -9f, 10f)), tones.field),
            Piece(at.path(circle(0f, -9f, 4f)), RankColors.Cream),
        )
    }

    private fun compass(tones: RankTones): List<Piece> {
        val mark = artPath("M-3-62H3V-39H-3Z")
        return listOf(
            Piece(artPath(circle(0f, 0f, 50f)), tones.edge, line = 6f),
            Piece(Path().apply { repeat(4) { addPath(mark.turned(90f * it)) } }, RankColors.Cream),
            Piece(artPath("M0-49L21 5 0 49-21-5Z").turned(33f), tones.shade),
            Piece(artPath("M0-44L16 0H-16Z").turned(33f), RankColors.Cream),
            Piece(artPath("M0 44L-16 0H16Z").turned(33f), tones.edge),
            Piece(artPath(circle(0f, 0f, 7f)), tones.shade),
        )
    }

    private fun swallow(tones: RankTones): List<Piece> {
        val at = Placed(x = 1f, y = -2f, scale = 0.86f)
        return listOf(
            Piece(
                at.path("M-66-40Q-17-32 2 0L9-8Q11-15 20-14L32-13 22-7Q22 1 15 8Q46 18 63 55Q34 32 0 25L-12 21-49 50-30 16-67 18-25 5Q-36-17-66-40Z"),
                RankColors.Cream,
            ),
            Piece(at.path("M-29-49Q8-40 10-16L-2-5Q-13-33-29-49Z"), tones.edge),
            Piece(at.path("M-23 5L-9 4 14 14-6 15Z"), tones.shade),
        )
    }

    private fun paw(): List<Piece> {
        val at = Placed(y = 1f, scale = 0.96f)
        return listOf(
            Piece(at.both(ellipse(18f, -39f, 13.7f, 20.5f, 9f) + ellipse(46f, -14f, 12.2f, 17.8f, 29f)), RankColors.Cream),
            Piece(at.path("M0-9C17-9 19 5 31 16C53 34 39 61 19 53Q0 45-19 53C-39 61-53 34-31 16C-19 5-17-9 0-9Z"), RankColors.Cream),
            Piece(at.path("M-34 40Q-31 50-11 43Q0 38 18 44Q31 50 36 37Q32 58 16 52Q0 46-18 53Q-32 58-34 40Z"), RankColors.Amber),
        )
    }

    private fun owl(tones: RankTones): List<Piece> {
        val at = Placed()
        return listOf(
            Piece(at.path("M-50-54L-20-40Q1-46 20-40L50-54 44-22Q57-1 42 27Q25 46 0 54Q-26 46-43 26Q-55 5-44-23Z"), tones.edge),
            Piece(at.both(circle(22f, -1f, 22f)), RankColors.Cream),
            Piece(at.both(circle(22f, -1f, 14f)), tones.shade),
            Piece(at.both(circle(21f, 0f, 6f)), RankColors.Amber),
            Piece(at.both("M3-15Q10-23 20-25L42-38 33-25Q19-20 3-8ZM9 30L22 23 16 35 7 39Z"), tones.shade),
            Piece(at.path("M-9 13L0 6 9 13 0 30Z"), tones.shade),
        )
    }

    private fun stag(tones: RankTones): List<Piece> {
        val at = Placed(y = -3f, scale = 0.93f)
        return listOf(
            Piece(
                at.both("M8-2Q50-17 55-32Q66-54 55-63Q56-44 47-36Q47-51 34-61Q41-41 34-28L21-19Q19-37 11-44Q15-23 10-16L3-9Z"),
                tones.edge,
            ),
            Piece(at.both("M11 7Q28-10 51-4Q45 13 24 16Z"), RankColors.Cream),
            Piece(at.path("M0-6L22 4V19L13 32 10 48Q0 55-10 48L-13 32-22 19V4Z"), RankColors.Cream),
            Piece(at.path("M-7 39Q0 36 7 39L3 45H-3Z"), tones.shade),
            Piece(at.both("M7 23L8 16 18 13 14 20Z"), tones.shade),
        )
    }

    /** A golden eagle: brown, with a pale nape and a grey beak, yellow where it begins. */
    private fun eagle(tones: RankTones): List<Piece> {
        val at = Placed(x = -1f, y = -3f, scale = 0.86f)
        return listOf(
            Piece(
                at.path(
                    "M-63 35Q-49 14-48-11Q-39-53 5-49L23-45 39-33 28-28 42-27Q62-23 62-2Q62 5 58 11Q53 1 43 4L24 9Q9 23 14 48L-3 40-10 52-21 38-36 48-34 32Z",
                ),
                RankColors.Eagle,
            ),
            Piece(at.path("M-63 35Q-49 14-48-11Q-39-53 5-49L23-45 30-40Q-6-42-18-14Q-22 6-21 38L-36 48-34 32Z"), RankColors.EagleNape),
            Piece(at.path("M21-22L42-25Q65-19 58 10Q54 0 42 3L24 10 14 18Z"), RankColors.EagleBeak),
            Piece(at.path("M21-22L37-24.3Q40-9 34 6L24 10 14 18Z"), RankColors.Amber),
            Piece(at.path("M-16-27L30-21 11-14Q1 2-8-10Z"), tones.shade),
            Piece(at.path(circle(2f, -14f, 4f)), RankColors.Amber),
            Piece(at.path("M-35-7L-29-22-23-25-33 12-46 23ZM-18 25L-17 7-10 0ZM20 4Q40-5 52 0L21 8Z"), tones.shade),
        )
    }

    /** Where a drawing goes in the emblem, and how large. */
    private class Placed(val x: Float = 0f, val y: Float = 0f, val scale: Float = 1f) {
        fun path(data: String) = artPath(data, x, y, scale)

        /** It and its reflection. */
        fun both(data: String) = Path().apply {
            addPath(path(data))
            addPath(artPath(data, x, y, -scale, scale))
        }
    }

    private fun circle(x: Float, y: Float, radius: Float) = ellipse(x, y, radius, radius, 0f)

    private fun ellipse(x: Float, y: Float, wide: Float, high: Float, turned: Float): String {
        val dx = wide * cos(Math.toRadians(turned.toDouble())).toFloat()
        val dy = wide * sin(Math.toRadians(turned.toDouble())).toFloat()
        return "M${x - dx} ${y - dy}a$wide $high $turned 1 0 ${2 * dx} ${2 * dy}a$wide $high $turned 1 0 ${-2 * dx} ${-2 * dy}Z"
    }

    private fun Path.turned(degrees: Float) = Path().also {
        it.addPath(this)
        it.transform(Matrix().apply { rotateZ(degrees) })
    }

    private fun Path.mirrored() = Path().also {
        it.addPath(this)
        it.transform(Matrix().apply { scale(-1f, 1f) })
    }
}
