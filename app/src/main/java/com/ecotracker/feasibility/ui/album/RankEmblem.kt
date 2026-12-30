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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.RankColors
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import kotlin.math.PI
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

    companion object {
        fun of(levelKey: String): Rank = entries.firstOrNull { it.key == levelKey } ?: Tourist
    }
}

/**
 * A small round landscape that gains one thing at each rank.
 *
 * @param progress the way towards the next rank, from 0 to 1, drawn as a ring. Null for no ring.
 * @param reached false for a rank still to come, which is grey.
 */
@Composable
fun RankEmblem(
    rank: Rank,
    modifier: Modifier = Modifier,
    progress: Float? = null,
    reached: Boolean = true,
) {
    val title = stringResource(rank.title)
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
            drawLandscape(rank.ordinal, radius = if (progress == null) 48f else 41f) { if (reached) it else it.grey() }
            if (progress != null) {
                drawCircle(line, radius = 46.5f, center = Center, style = Stroke(5f))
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
fun RankButton(rank: Rank, progress: Float, onProfile: () -> Unit, modifier: Modifier = Modifier, notice: Notice? = null) {
    val colors = AlbumTheme.colors
    val label = stringResource(R.string.open_card, stringResource(rank.title)) + notice?.let { ". ${it.text}" }.orEmpty()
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
internal fun MainPageTitle(title: String, rank: Rank, progress: Float, onProfile: () -> Unit, notice: Notice? = null) =
    PageTitle(title, after = { RankButton(rank, progress, onProfile, notice = notice) })

internal val EMBLEM = 56.dp

private val Center = Offset(50f, 50f)

private fun DrawScope.drawLandscape(rank: Int, radius: Float, tone: (Color) -> Color) {
    val circle = Path().apply {
        addRoundRect(RoundRect(Rect(Center, radius), CornerRadius(radius)))
    }
    val (sky, sun) = RankColors.SkyAndSun[rank]
    fun shape(path: Path, color: Color) = drawPath(path, tone(color))
    clipPath(circle) {
        drawRect(tone(sky), size = Size(100f, 100f))
        val sunCenter = Offset(50f, 62f - rank * 5.5f)
        if (rank >= 6) {
            repeat(16) {
                val angle = it * PI / 8
                val direction = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                drawLine(tone(sun), sunCenter + direction * 20f, sunCenter + direction * 27f, strokeWidth = 2.6f)
            }
        }
        drawCircle(tone(sun), radius = 15f, center = sunCenter)
        if (rank >= 3) {
            shape(Art.mountains, if (rank >= 5) RankColors.MountainAtDusk else RankColors.Mountain)
            shape(Art.snow, RankColors.SnowAndTent)
        }
        if (rank >= 1) shape(Art.hill, RankColors.Hill)
        shape(Art.ground, RankColors.Ground)
        if (rank >= 2) {
            shape(Art.trunk, RankColors.Tree)
            shape(Art.crown, RankColors.Tree)
        }
        if (rank >= 4) {
            shape(Art.tent, RankColors.SnowAndTent)
            shape(Art.tentDoor, RankColors.TentDoor)
        }
        if (rank >= 5) shape(Art.eagle, if (rank >= 6) RankColors.SnowAndTent else RankColors.Eagle)
    }
}

/** The same lightness without the colour. */
private fun Color.grey(): Color {
    val value = luminance().pow(1 / 2.2f)
    return Color(value, value, value)
}

private object Art {
    val mountains = artPath("M0 74L24 42 38 58 58 34 82 62 100 50V100H0Z")
    val snow = artPath("M58 34L67 45 60 43 55 48 50 43Z")
    val hill = artPath("M0 72C20 60 40 62 60 70S90 72 100 66V100H0Z")
    val ground = artPath("M0 86C24 70 56 72 100 88V100H0Z")
    val trunk = artPath("M22 84C23 74 22 70 20 62H24C26 70 26 76 27 84Z")
    val crown = artPath("M8 63C8 52 16 48 23 48S38 53 38 63C28 67 17 67 8 63Z")
    val tent = artPath("M58 84L70 68 82 84Z")
    val tentDoor = artPath("M67 84L70 74 74 84Z")
    val eagle = artPath("M62 24C67 19 71 20 74 24 77 20 81 19 86 24 81 22 77 24 74 28 71 24 67 22 62 24Z")
}
