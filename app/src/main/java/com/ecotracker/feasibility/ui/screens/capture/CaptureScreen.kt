package com.wildlife.feasibility.ui.screens.capture

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.FactRow
import com.wildlife.feasibility.ui.album.IconCircle
import com.wildlife.feasibility.ui.album.TextLink
import com.wildlife.feasibility.ui.album.UserPhoto
import com.wildlife.feasibility.ui.album.VERY_LARGE_TEXT
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.album.WildlifeSheet
import com.wildlife.feasibility.ui.album.WildlifeStrip
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.longText
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.screens.records.PlainPage
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class SharedPhotoUi(val uri: String, val takenAt: LocalDateTime?, val hasLocation: Boolean)

enum class CaptureProblem(val text: Int) {
    NO_PICKER(R.string.share_no_picker),
    NOT_OPENED(R.string.share_not_opened),
    /** Android gives permission to read a photo only for a while. */
    CHOOSE_AGAIN(R.string.share_choose_again),
    NO_BROWSER(R.string.share_no_browser),
}

data class CaptureUiState(
    val photos: List<SharedPhotoUi> = emptyList(),
    /** The chosen photos are being opened, which takes time when they are not on the phone. */
    val opening: Boolean = false,
    val accountLinked: Boolean = true,
    val problem: CaptureProblem? = null,
    val notInstalled: Boolean = false,
)

data class CaptureActions(
    val onBack: () -> Unit = {},
    val onChoose: () -> Unit = {},
    val onRemove: (String) -> Unit = {},
    val onShare: () -> Unit = {},
    val onLink: () -> Unit = {},
    val onInstall: () -> Unit = {},
    val onWebsite: () -> Unit = {},
    val onCloseNotInstalled: () -> Unit = {},
)

/** One step between the phone's photos and iNaturalist's own form: `docs/style.md` §10.15. */
@Composable
fun CaptureScreen(state: CaptureUiState, actions: CaptureActions) =
    PlainPage(stringResource(R.string.share_title), actions.onBack) {
        val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
        val columns = when {
            LocalDensity.current.fontScale >= VERY_LARGE_TEXT -> 1
            landscape -> 4
            else -> 2
        }
        LazyColumn(contentPadding = pageEnd(), verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Screen)) {
            item {
                val chosen = state.photos.isNotEmpty()
                Text(
                    stringResource(if (chosen) R.string.share_same_animal else R.string.share_intro), Inside,
                    style = if (chosen) AlbumTheme.type.body else AlbumTheme.type.lead,
                )
            }
            if (state.problem != null) item {
                WildlifeStrip(
                    AlbumIcons.Photos, stringResource(state.problem.text),
                    Inside.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            // In landscape a large photo would not fit on the screen.
            if (state.photos.isNotEmpty()) photos(state.photos, columns, firstIsLarge = !landscape, actions.onRemove)
            item { Next(state, actions) }
        }
        if (state.notInstalled) NotInstalled(actions)
    }

private val Inside = Modifier.padding(horizontal = WildlifeSpacing.Screen)

private fun LazyListScope.photos(
    photos: List<SharedPhotoUi>, columns: Int, firstIsLarge: Boolean, onRemove: (String) -> Unit,
) {
    val large = if (firstIsLarge) 1 else 0
    if (firstIsLarge) item(photos.first().uri) {
        Photo(photos.first(), 1, photos.size, LARGE_PHOTO, Inside, onRemove)
    }
    photos.drop(large).chunked(columns).forEachIndexed { row, inRow ->
        item(inRow.first().uri) {
            Row(Inside, Arrangement.spacedBy(AlbumDimens.GridTwoColumnGap)) {
                inRow.forEachIndexed { i, photo ->
                    Photo(photo, large + row * columns + i + 1, photos.size, 1f, Modifier.weight(1f), onRemove)
                }
                repeat(columns - inRow.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Photo(
    photo: SharedPhotoUi, number: Int, total: Int, ratio: Float, modifier: Modifier, onRemove: (String) -> Unit,
) = Column(modifier) {
    Box {
        UserPhoto(
            photo.uri, "", Modifier.fillMaxWidth().aspectRatio(ratio).clip(AlbumShapes.Panel),
            description = stringResource(R.string.sighting_photo, number, total),
        )
        IconCircle(
            AlbumIcons.Close, stringResource(R.string.share_remove, number), { onRemove(photo.uri) },
            Modifier.align(Alignment.TopEnd).padding(WildlifeSpacing.Small), floating = true,
        )
    }
    Text(
        photo.takenAt?.text() ?: stringResource(R.string.share_no_date),
        Modifier.padding(top = WildlifeSpacing.Small), style = AlbumTheme.type.label,
    )
    Text(
        stringResource(if (photo.hasLocation) R.string.share_location else R.string.share_no_location),
        style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft,
    )
}

@Composable
private fun LocalDateTime.text() =
    stringResource(R.string.sighting_time, toLocalDate().longText(appLocale()), format(hourAndMinute))

/** What is missing in the photos, and what to do with them. */
@Composable
private fun Next(state: CaptureUiState, actions: CaptureActions) =
    Column(Inside, Arrangement.spacedBy(WildlifeSpacing.Card)) {
        val chosen = state.photos.isNotEmpty()
        missing(state.photos)?.let { WildlifeStrip(AlbumIcons.Map, stringResource(it)) }
        if (!state.accountLinked) {
            WildlifeStrip(
                AlbumIcons.Camera, stringResource(R.string.share_link),
                action = stringResource(R.string.link), onAction = actions.onLink,
            )
        }
        if (chosen) WildlifeButton(stringResource(R.string.share_continue), actions.onShare)
        val choose = when {
            state.opening -> R.string.share_opening
            chosen -> R.string.share_add
            else -> R.string.share_choose
        }
        WildlifeButton(
            stringResource(choose), actions.onChoose, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            secondary = chosen,
        )
        if (chosen) {
            Text(
                stringResource(R.string.share_then), style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft,
            )
        } else {
            Column(Modifier.padding(top = WildlifeSpacing.Card)) {
                FactRow(AlbumIcons.Camera, stringResource(R.string.share_fact_opens))
                FactRow(AlbumIcons.Check, stringResource(R.string.share_fact_submit))
                FactRow(AlbumIcons.Album, stringResource(R.string.share_fact_album))
                HorizontalDivider(color = AlbumTheme.colors.line)
            }
        }
    }

/** iNaturalist takes the date and the place from any of the photos, so one that has them is enough. */
internal fun missing(photos: List<SharedPhotoUi>): Int? {
    if (photos.isEmpty()) return null
    val noDate = photos.all { it.takenAt == null }
    val noLocation = photos.none(SharedPhotoUi::hasLocation)
    return when {
        noDate && noLocation -> R.string.share_missing_both
        noDate -> R.string.share_missing_date
        noLocation -> R.string.share_missing_location
        else -> null
    }
}

@Composable
private fun NotInstalled(actions: CaptureActions) =
    WildlifeSheet(stringResource(R.string.share_not_installed), actions.onCloseNotInstalled) {
        Text(stringResource(R.string.share_not_installed_text), style = AlbumTheme.type.body)
        WildlifeButton(
            stringResource(R.string.share_install), actions.onInstall, Modifier.padding(top = WildlifeSpacing.Screen),
        )
        TextLink(stringResource(R.string.share_website), actions.onWebsite, Modifier.fillMaxWidth())
    }

private const val LARGE_PHOTO = 16f / 11
private val hourAndMinute = DateTimeFormatter.ofPattern("HH:mm")
