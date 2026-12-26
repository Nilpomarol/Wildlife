package com.wildlife.feasibility.ui.screens.records

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.SightingCard
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** Where Records, the outings and the sightings can lead. */
data class RecordsActions(
    val onSpecies: (taxonId: Long, name: String, regionKey: String?) -> Unit = { _, _, _ -> },
    val onSighting: (uuid: String) -> Unit = {},
    /** Another sighting in the place of the open one, so that back does not go through all of them. */
    val onOtherSighting: (uuid: String) -> Unit = {},
    val onOuting: (id: String) -> Unit = {},
    val onPhotos: () -> Unit = {},
    val onPlaces: () -> Unit = {},
    val onOutings: () -> Unit = {},
    val onCollection: () -> Unit = {},
    val onNearby: () -> Unit = {},
    val onGoal: (Goal) -> Unit = {},
    val onProfile: () -> Unit = {},
    val onCapture: () -> Unit = {},
    val onLink: () -> Unit = {},
    val onCreateAccount: () -> Unit = {},
    val onSync: () -> Unit = {},
    val onINaturalist: () -> Unit = {},
    val onHideShared: () -> Unit = {},
    val onHiddenFromMap: (uuid: String, hidden: Boolean) -> Unit = { _, _ -> },
    val onOpenObservation: (uuid: String) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** An outing as a cover: [tall] for the trips. */
@Composable
internal fun OutingCover(outing: RecordOuting, onClick: () -> Unit, modifier: Modifier = Modifier, tall: Boolean = false) =
    SightingCard(
        outing.best.photoUrl, outing.best.group,
        title = outing.title(),
        lines = listOf(outing.coverDate()),
        onClickLabel = stringResource(R.string.outing_open),
        onClick = onClick,
        // Room for the shadow.
        modifier = modifier.padding(bottom = WildlifeSpacing.Micro).width(if (tall) 238.dp else 172.dp),
        photoRatio = if (tall) 0.86f else 1.28f,
        titleStyle = if (tall) AlbumTheme.type.section else AlbumTheme.type.cardNameTwo,
    )

/** One dot per page, with the open one filled. What it means is said by the pages themselves. */
@Composable
internal fun PageDots(count: Int, open: Int, modifier: Modifier = Modifier) {
    if (count < 2) return
    val ink = AlbumTheme.colors.ink
    Row(modifier, Arrangement.spacedBy(WildlifeSpacing.Small)) {
        repeat(count) {
            Spacer(
                Modifier.size(9.dp).then(
                    if (it == open) Modifier.background(ink, CircleShape)
                    else Modifier.border(AlbumDimens.Dash, ink, CircleShape),
                ),
            )
        }
    }
}

/** Keeps the clock legible while a page scrolls under it. */
@Composable
internal fun StatusBarCover() = Spacer(
    Modifier
        .fillMaxWidth()
        .windowInsetsTopHeight(WindowInsets.statusBars)
        .background(AlbumTheme.colors.page.copy(alpha = 0.86f)),
)
