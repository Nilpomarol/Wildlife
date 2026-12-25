package com.wildlife.feasibility.ui.album

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.AwardColors
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** The awards of `docs/ui_architecture.md` §6.6. The first two exist once per region. */
enum class Award(
    @StringRes val title: Int,
    internal val color: Color,
    /** Path data on a 100 unit square, and how solid each part is. */
    private vararg val shapes: Pair<String, Float>,
) {
    Essentials(
        R.string.award_essentials, AwardColors.Essentials,
        "M50 25l7.6 16.5 18 2-13.4 12.3 3.7 17.7L50 64.6 34.1 73.5l3.7-17.7L24.4 43.5l18-2z" to 1f,
    ),
    Icons(
        R.string.award_icons, AwardColors.Icons,
        "M56 36a8 8 0 1 0 16 0a8 8 0 1 0-16 0zM20 70L42 32 56 54 62 46 80 70Z" to 1f,
    ),
    TenOfASeries(
        R.string.award_series, AwardColors.Series,
        (card(29, 27) + card(53, 27) + card(29, 54) + card(53, 54)) to 1f,
    ),
    FourSeasons(
        R.string.award_seasons, AwardColors.Seasons,
        "M48 48V24A26 26 0 0 0 22 48ZM52 52V78A26 26 0 0 0 78 52Z" to 1f,
        "M52 48V24A26 26 0 0 1 78 48ZM48 52V78A26 26 0 0 1 22 52Z" to 0.72f,
    ),
    AllFiveGroups(
        R.string.award_groups, AwardColors.Groups,
        (dot(50, 29) + dot(71, 44) + dot(63, 68) + dot(37, 68) + dot(29, 44)) to 1f,
    ),
    OldFriends(
        R.string.award_old_friends, AwardColors.OldFriends,
        "M50 76C30 62 24 52 24 42A13 13 0 0 1 50 38 13 13 0 0 1 76 42C76 52 70 62 50 76Z" to 1f,
    ),
    ;

    internal val paths by lazy { shapes.map { (data, solid) -> artPath(data) to solid } }
}

private fun card(x: Int, y: Int) =
    "M${x + 3} ${y}h12a3 3 0 0 1 3 3v15a3 3 0 0 1-3 3h-12a3 3 0 0 1-3-3v-15a3 3 0 0 1 3-3z"

private fun dot(x: Int, y: Int) = "M${x - 9} ${y}a9 9 0 1 0 18 0a9 9 0 1 0-18 0z"

/**
 * An award with its name. Earned ones are filled; the others have a dashed edge and a count.
 *
 * @param detail where or with what, such as the region or the series.
 */
@Composable
fun AwardBadge(
    award: Award,
    progress: Int,
    total: Int,
    modifier: Modifier = Modifier,
    detail: String? = null,
) {
    val earned = progress >= total
    val count = stringResource(R.string.count_of, progress, total)
    val state = if (earned) stringResource(R.string.award_earned) else count
    Column(
        modifier.semantics(mergeDescendants = true) { stateDescription = state },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AwardDisc(award, earned, Modifier.size(92.dp))
        Text(
            stringResource(award.title),
            Modifier.padding(top = WildlifeSpacing.Small),
            style = AlbumTheme.type.button,
            textAlign = TextAlign.Center,
        )
        if (detail != null) {
            Text(
                detail,
                Modifier.padding(top = WildlifeSpacing.Micro),
                style = AlbumTheme.type.credit,
                color = AlbumTheme.colors.inkSoft,
                textAlign = TextAlign.Center,
            )
        }
        if (!earned) {
            Text(
                count,
                Modifier.padding(top = WildlifeSpacing.Micro),
                style = AlbumTheme.type.cardName,
                color = AlbumTheme.colors.number,
            )
        }
    }
}

/** Only the disc, for a place that already names the award. */
@Composable
fun AwardDisc(award: Award, earned: Boolean, modifier: Modifier = Modifier) {
    val ink = AlbumTheme.colors.ink
    Canvas(modifier) {
        inArtUnits(100f) {
            val center = Offset(50f, 50f)
            if (earned) drawCircle(award.color, radius = 46f, center = center) else {
                drawCircle(
                    ink, radius = 46f, center = center,
                    style = Stroke(2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))),
                )
            }
            award.paths.forEach { (path, solid) ->
                drawPath(path, if (earned) AwardColors.Shape else ink, alpha = solid * if (earned) 1f else 0.55f)
            }
        }
    }
}
