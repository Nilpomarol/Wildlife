package com.wildlife.feasibility.ui.screens.records

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.LARGE_TEXT
import com.wildlife.feasibility.ui.album.SightingCard
import com.wildlife.feasibility.ui.album.UserPhoto
import com.wildlife.feasibility.ui.album.WildlifeLoading
import com.wildlife.feasibility.ui.screens.collection.AlbumBackground
import com.wildlife.feasibility.ui.screens.collection.PageBar
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** Where Records, its pages and the profile can lead. */
data class RecordsActions(
    val onSpecies: (taxonId: Long, name: String, regionKey: String?) -> Unit = { _, _, _ -> },
    val onSighting: (uuid: String) -> Unit = {},
    /** Another sighting in the place of the open one, so that back does not go through all of them. */
    val onOtherSighting: (uuid: String) -> Unit = {},
    val onOuting: (id: String) -> Unit = {},
    val onPhotos: () -> Unit = {},
    val onPlaces: () -> Unit = {},
    val onTimeline: () -> Unit = {},
    val onPlace: (id: String) -> Unit = {},
    val onNotOnMap: () -> Unit = {},
    val onNotInAlbum: () -> Unit = {},
    val onCollection: () -> Unit = {},
    val onNearby: () -> Unit = {},
    val onGoal: (Goal) -> Unit = {},
    /** The page to choose another one. */
    val onGoals: () -> Unit = {},
    val onChooseGoal: (Goal) -> Unit = {},
    val onProfile: () -> Unit = {},
    val onAwards: () -> Unit = {},
    val onStatistics: () -> Unit = {},
    val onSettings: () -> Unit = {},
    val onAccount: () -> Unit = {},
    /** The page that explains how recent the data is. */
    val onData: () -> Unit = {},
    val onRegion: (regionKey: String) -> Unit = {},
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

/** The look and the bar shared by the pages without a picture on top. */
@Composable
internal fun RecordsPage(
    title: String,
    state: RecordsUiState,
    actions: RecordsActions,
    regionKey: String? = state.records?.latestRegion,
    content: @Composable (Records) -> Unit,
) = PlainPage(title, actions.onBack, regionKey) {
    if (state.records != null) content(state.records)
    else if (state.loading) WildlifeLoading(stringResource(R.string.records_loading))
}

/** The same page when it does not need the sightings. */
@Composable
internal fun PlainPage(
    title: String,
    onBack: () -> Unit,
    regionKey: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) = AlbumTheme(regionKey) {
    AlbumBackground {
        Column(Modifier.statusBarsPadding()) {
            PageBar(title, AlbumIcons.Back, stringResource(R.string.back), onBack)
            content()
        }
    }
}

/** The room of the back button on a page that has no picture under it. */
@Composable
internal fun underBack() = Modifier.statusBarsPadding().padding(top = AlbumDimens.Target + WildlifeSpacing.Small)

/** The photo on top of an outing or a place. */
@Composable
internal fun largePhotoHeight(): Dp {
    val phone = LocalConfiguration.current
    return when {
        phone.orientation == Configuration.ORIENTATION_LANDSCAPE -> 240.dp
        phone.smallestScreenWidthDp < 400 -> 360.dp
        else -> 460.dp
    }
}

/** A small photo with the edge of a card, at the start of a row. */
@Composable
internal fun Thumbnail(sighting: Sighting, size: Dp) = UserPhoto(
    sighting.photoUrl, sighting.group,
    Modifier
        .size(size)
        .shadow(AlbumDimens.CardElevation, AlbumShapes.Card)
        .background(AlbumTheme.colors.card, AlbumShapes.Card)
        .padding(3.dp)
        .clip(AlbumShapes.CardPhoto),
)

/** The name of a group of photos, with something about it on the right, or below with large text. */
@Composable
internal fun GroupHeader(title: String, detail: String, onClick: (() -> Unit)? = null) {
    val row = Modifier
        .fillMaxWidth()
        .padding(top = WildlifeSpacing.Card)
        .then(
            if (onClick == null) Modifier
            else Modifier.clickable(onClickLabel = stringResource(R.string.outing_open), role = Role.Button, onClick = onClick),
        )
        .heightIn(min = AlbumDimens.Target)
        .padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Small)
    val name = Modifier.semantics { heading() }
    val small = AlbumTheme.type.small.copy(color = AlbumTheme.colors.inkSoft)
    if (LocalDensity.current.fontScale >= LARGE_TEXT) {
        Column(row) {
            Text(title, name, style = AlbumTheme.type.section)
            if (detail.isNotEmpty()) Text(detail, style = small)
        }
    } else {
        Row(row, Arrangement.spacedBy(WildlifeSpacing.Card)) {
            Text(title, name.weight(1f).alignByBaseline(), style = AlbumTheme.type.section)
            Text(detail, Modifier.alignByBaseline(), style = small)
        }
    }
}

/** One of the rows of [photoRows]. */
@Composable
internal fun PhotoRow(photos: List<Sighting>, rowWidth: Float, onSighting: (String) -> Unit) = Row(
    Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(bottom = 6.dp).fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
) {
    photos.forEach { sighting ->
        UserPhoto(
            sighting.photoUrl, sighting.group,
            Modifier
                .weight(sighting.ratio)
                .aspectRatio(sighting.ratio)
                .clip(AlbumShapes.Card)
                .clickable(onClickLabel = stringResource(R.string.species_open_sighting), role = Role.Button) {
                    onSighting(sighting.uuid)
                },
            description = sighting.title(),
        )
    }
    // A last row with little in it would be much higher than the others.
    val missing = rowWidth / 1.25f - photos.map(Sighting::ratio).sum()
    if (missing > 0.05f) Spacer(Modifier.weight(missing))
}

/** One sighting in a list. A captive animal says so in an outlined label. */
@Composable
internal fun SightingRow(
    sighting: Sighting, line: String, onSighting: (String) -> Unit, action: (@Composable () -> Unit)? = null,
) = Row(
    Modifier.fillMaxWidth().padding(end = if (action == null) 0.dp else WildlifeSpacing.Small),
    verticalAlignment = Alignment.CenterVertically,
) {
    Row(
        Modifier
            .weight(1f)
            .clickable(onClickLabel = stringResource(R.string.species_open_sighting), role = Role.Button) {
                onSighting(sighting.uuid)
            }
            .padding(horizontal = WildlifeSpacing.Screen, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Thumbnail(sighting, 64.dp)
        Column {
            Text(sighting.title(), style = AlbumTheme.type.cardNameTwo.styled(sighting))
            if (sighting.observation.captive) {
                Text(
                    stringResource(R.string.sighting_captive),
                    Modifier
                        .padding(vertical = WildlifeSpacing.Micro)
                        .border(AlbumDimens.Dash, AlbumTheme.colors.inkSoft, AlbumShapes.CardFive)
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                    style = AlbumTheme.type.credit,
                )
            }
            Text(line, style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft)
        }
    }
    action?.invoke()
}

/** Scientific names are in italics. */
internal fun TextStyle.styled(sighting: Sighting): TextStyle =
    if (sighting.nameIsScientific && sighting.name != null) copy(fontStyle = FontStyle.Italic) else this

/** Very long or very high photos are cut, so that a row does not depend on one of them. */
internal val Sighting.ratio: Float get() = (observation.photoRatio ?: 1.33f).coerceIn(0.7f, 1.9f)

/** How many times wider than high a full row of photos is. */
@Composable
internal fun photoRowWidth(): Float =
    (LocalConfiguration.current.screenWidthDp - 2 * WildlifeSpacing.Screen.value) / PHOTO_HEIGHT

private const val PHOTO_HEIGHT = 150f
