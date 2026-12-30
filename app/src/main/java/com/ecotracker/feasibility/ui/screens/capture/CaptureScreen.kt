package com.wildlife.feasibility.ui.screens.capture

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.NearbyCachePolicy
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.IconCircle
import com.wildlife.feasibility.ui.album.MapMarks
import com.wildlife.feasibility.ui.album.OutlinedLabel
import com.wildlife.feasibility.ui.album.RegionPoster
import com.wildlife.feasibility.ui.album.SmallButton
import com.wildlife.feasibility.ui.album.Step
import com.wildlife.feasibility.ui.album.StepList
import com.wildlife.feasibility.ui.album.StillMap
import com.wildlife.feasibility.ui.album.TextLink
import com.wildlife.feasibility.ui.album.UserPhoto
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.album.WildlifeSheet
import com.wildlife.feasibility.ui.album.WildlifeStrip
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.longText
import com.wildlife.feasibility.ui.screens.map.mapArea
import com.wildlife.feasibility.ui.screens.records.PlainPage
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumRegions
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.LocalAppRegion
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class SharedPhotoUi(
    val uri: String, val takenAt: LocalDateTime?, val latitude: Double? = null, val longitude: Double? = null,
) {
    val hasLocation: Boolean get() = latitude != null && longitude != null
}

enum class CaptureProblem(val text: Int) {
    NO_PICKER(R.string.share_no_picker),
    NOT_OPENED(R.string.share_not_opened),
    /** Android gives permission to read a photo only for a while. */
    CHOOSE_AGAIN(R.string.share_choose_again),
    NO_BROWSER(R.string.share_no_browser),
}

data class CaptureUiState(
    /** The first one is the main one in iNaturalist. */
    val photos: List<SharedPhotoUi> = emptyList(),
    /** How many of the chosen photos are being opened, which takes time when they are not on the phone. */
    val opening: Int = 0,
    val accountLinked: Boolean = true,
    /** Whether Android lets the app read the location inside the photos. */
    val locationAllowed: Boolean = true,
    /** The name of the place of the photos, once it is known. */
    val place: String? = null,
    val problem: CaptureProblem? = null,
    val notInstalled: Boolean = false,
)

data class CaptureActions(
    val onBack: () -> Unit = {},
    val onChoose: () -> Unit = {},
    val onRemove: (String) -> Unit = {},
    val onFirst: (String) -> Unit = {},
    val onAllowLocation: () -> Unit = {},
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
        val begun = state.photos.isNotEmpty() || state.opening > 0
        // The button follows the content, and stays at the bottom when the content does not fit.
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(bottom = WildlifeSpacing.Small),
            Arrangement.spacedBy(WildlifeSpacing.Screen),
        ) {
            if (state.problem != null) {
                WildlifeStrip(
                    AlbumIcons.Photos, stringResource(state.problem.text),
                    Inside.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            if (begun) Chosen(state, actions) else Steps()
            if (!state.accountLinked) {
                WildlifeStrip(
                    AlbumIcons.Link, stringResource(R.string.share_link), Inside,
                    action = stringResource(R.string.link), onAction = actions.onLink,
                )
            }
        }
        Column(Inside.navigationBarsPadding().padding(top = WildlifeSpacing.Small, bottom = WildlifeSpacing.Screen), Arrangement.spacedBy(WildlifeSpacing.Small)) {
            val note = when {
                state.photos.isNotEmpty() -> {
                    WildlifeButton(stringResource(R.string.share_continue), actions.onShare) {
                        Icon(AlbumIcons.INaturalist, null, tint = AlbumTheme.colors.onButton)
                    }
                    R.string.share_then
                }
                begun -> null
                else -> {
                    WildlifeButton(stringResource(R.string.share_choose), actions.onChoose) {
                        Icon(AlbumIcons.Photos, null, tint = AlbumTheme.colors.onButton)
                    }
                    R.string.share_permission_why.takeIf { !state.locationAllowed }
                }
            }
            // In landscape it would take the place of the photos.
            if (note != null && !landscape()) {
                Text(stringResource(note), style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft)
            }
        }
        if (state.notInstalled) NotInstalled(actions)
    }

private val Inside = Modifier.padding(horizontal = WildlifeSpacing.Screen)

@Composable
private fun landscape() = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

/** What will happen, over the landscape of the region where it ends. */
@Composable
private fun Steps() = Column(Inside.fillMaxWidth().clip(AlbumShapes.Card).background(AlbumTheme.colors.surface)) {
    StepList(steps(), Modifier.padding(WildlifeSpacing.Screen))
    if (!landscape()) {
        RegionPoster(
            LocalAppRegion.current ?: AlbumRegions.MEDITERRANEAN, layers = 6, Modifier.fillMaxWidth().height(REGION_HEIGHT), decorative = true,
        )
    }
}

@Composable
private fun steps() = listOf(
    Step(AlbumIcons.Photos, stringResource(R.string.share_step_choose), stringResource(R.string.share_step_choose_text)),
    Step(AlbumIcons.INaturalist, stringResource(R.string.share_step_send), stringResource(R.string.share_step_send_text)),
    Step(AlbumIcons.Globe, stringResource(R.string.share_step_enter), stringResource(R.string.share_step_enter_text)),
)

/** One photo large, all of them in a row, and what they say of the observation. */
@Composable
private fun Chosen(state: CaptureUiState, actions: CaptureActions) {
    val photos = state.photos
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val shown = photos.firstOrNull { it.uri == open } ?: photos.firstOrNull()
    Text(stringResource(R.string.share_same_animal), Inside, style = AlbumTheme.type.body)
    val size = Inside.fillMaxWidth().then(if (landscape()) Modifier.height(200.dp) else Modifier.aspectRatio(AlbumDimens.PHOTO_RATIO_WIDE)).clip(AlbumShapes.Card)
    if (shown == null) Box(size.background(AlbumTheme.colors.slot)) else Large(shown, photos, size, actions)
    if (photos.size + state.opening > 1) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()).then(Inside), Arrangement.spacedBy(WildlifeSpacing.Small),
        ) {
            photos.forEachIndexed { i, photo -> Small(photo, i + 1, photo == shown, { open = photo.uri }) { actions.onRemove(photo.uri) } }
            repeat(state.opening) { Box(Modifier.size(SMALL_PHOTO).background(AlbumTheme.colors.slot, AlbumShapes.Card)) }
            Box(
                Modifier.size(SMALL_PHOTO).clip(AlbumShapes.Card).background(AlbumTheme.colors.surface)
                    .clickable(role = Role.Button, onClick = actions.onChoose),
                Alignment.Center,
            ) { Icon(AlbumIcons.Plus, stringResource(R.string.share_add), Modifier.size(32.dp)) }
        }
    }
    if (state.opening > 0) {
        Text(
            stringResource(R.string.share_opening), Inside.semantics { liveRegion = LiveRegionMode.Polite },
            style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft,
        )
    }
    if (photos.isNotEmpty()) {
        doubt(photos)?.let { WildlifeStrip(AlbumIcons.Question, stringResource(it), Inside) }
        Details(state, actions.onAllowLocation)
        WildlifeButton(stringResource(R.string.share_add), actions.onChoose, Inside, secondary = true) {
            Icon(AlbumIcons.Plus, null, tint = AlbumTheme.colors.ink)
        }
    }
}

@Composable
private fun Large(photo: SharedPhotoUi, photos: List<SharedPhotoUi>, size: Modifier, actions: CaptureActions) = Box {
    val number = photos.indexOf(photo) + 1
    UserPhoto(photo.uri, "", size, description = stringResource(R.string.sighting_photo, number, photos.size))
    val corner = Inside.padding(WildlifeSpacing.Small)
    IconCircle(
        AlbumIcons.Bin, stringResource(R.string.share_remove, number), { actions.onRemove(photo.uri) }, corner.align(Alignment.TopEnd),
        floating = true,
    )
    val first = corner.align(Alignment.BottomStart)
    if (photos.size > 1) {
        if (number == 1) OutlinedLabel(stringResource(R.string.share_is_first), AlbumTheme.colors.ink, first, AlbumTheme.colors.surface, large = true)
        else stringResource(R.string.share_first).let { SmallButton(AlbumIcons.Photos, it, it, { actions.onFirst(photo.uri) }, first) }
    }
}

@Composable
private fun Small(photo: SharedPhotoUi, number: Int, shown: Boolean, onShow: () -> Unit, onRemove: () -> Unit) = Box {
    val show = stringResource(R.string.share_show, number)
    UserPhoto(
        photo.uri, "",
        Modifier.size(SMALL_PHOTO).clip(AlbumShapes.Card)
            .then(if (shown) Modifier.border(AlbumDimens.FrameMark, AlbumTheme.colors.ink, AlbumShapes.Card) else Modifier)
            .selectable(shown, role = Role.Tab, onClick = onShow).semantics { contentDescription = show },
    )
    IconCircle(AlbumIcons.Bin, stringResource(R.string.share_remove, number), onRemove, Modifier.align(Alignment.TopEnd), small = true)
}

/** When and where, once for all the photos: iNaturalist takes them from any that has them. */
@Composable
private fun Details(state: CaptureUiState, onAllowLocation: () -> Unit) = Column(
    Inside.fillMaxWidth().background(AlbumTheme.colors.surface, AlbumShapes.Card).clip(AlbumShapes.Card),
) {
    val addThere = stringResource(R.string.share_add_there)
    val takenAt = state.photos.firstNotNullOfOrNull(SharedPhotoUi::takenAt)
    if (takenAt == null) Detail(AlbumIcons.Calendar, stringResource(R.string.share_no_date), addThere, missing = true)
    else Detail(AlbumIcons.Calendar, takenAt.toLocalDate().longText(appLocale()), takenAt.format(hourAndMinute))
    val located = state.photos.firstOrNull(SharedPhotoUi::hasLocation)
    when {
        located != null -> {
            Detail(AlbumIcons.Place, state.place ?: stringResource(R.string.share_place_found), null)
            val area = mapArea(located.latitude!!, located.longitude!!)
            if (area != null) {
                StillMap(
                    remember(area, state.place) { MapMarks(own = mapOf(area to state.place)) }, stringResource(R.string.share_map),
                    stringResource(R.string.sighting_map_note), listOf(area),
                )
            }
        }
        state.locationAllowed -> Detail(AlbumIcons.Place, stringResource(R.string.share_no_location), addThere, missing = true)
        else -> Detail(
            AlbumIcons.Place, stringResource(R.string.share_hidden_location), stringResource(R.string.share_hidden_location_text),
            missing = true, action = stringResource(R.string.share_allow), onAction = onAllowLocation,
        )
    }
}

@Composable
private fun Detail(
    icon: ImageVector, title: String, text: String?, missing: Boolean = false, action: String? = null, onAction: () -> Unit = {},
) {
    val colors = AlbumTheme.colors
    val ink = if (missing) colors.waiting.ink else colors.ink
    Row(
        Modifier.fillMaxWidth().then(if (missing) Modifier.background(colors.waiting.fill) else Modifier).padding(WildlifeSpacing.Card),
        Arrangement.spacedBy(WildlifeSpacing.Card), Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(24.dp), tint = ink)
        Column(Modifier.weight(1f)) {
            Text(title, style = AlbumTheme.type.label, color = ink)
            if (text != null) Text(text, style = AlbumTheme.type.small, color = if (missing) ink else colors.inkSoft)
            // The space inside the link lines it up with the text.
            if (action != null) TextLink(action, onAction, Modifier.offset(x = -WildlifeSpacing.Small))
        }
    }
}

/** Why the photos may be of more than one animal. */
internal fun doubt(photos: List<SharedPhotoUi>): Int? {
    val days = photos.mapNotNull { it.takenAt?.toLocalDate() }.distinct()
    val places = photos.filter(SharedPhotoUi::hasLocation)
    val from = places.firstOrNull()
    return when {
        days.size > 1 -> R.string.share_other_days
        places.any { NearbyCachePolicy.distanceKm(from!!.latitude!!, from.longitude!!, it.latitude!!, it.longitude!!) > SAME_PLACE_KM } ->
            R.string.share_other_places
        else -> null
    }
}

@Composable
private fun NotInstalled(actions: CaptureActions) =
    WildlifeSheet(stringResource(R.string.share_not_installed), actions.onCloseNotInstalled) {
        Text(stringResource(R.string.share_not_installed_text), style = AlbumTheme.type.body)
        WildlifeButton(
            stringResource(R.string.share_install), actions.onInstall, Modifier.padding(top = WildlifeSpacing.Screen),
        ) { Icon(AlbumIcons.INaturalist, null, tint = AlbumTheme.colors.onButton) }
        TextLink(stringResource(R.string.share_website), actions.onWebsite, Modifier.fillMaxWidth())
    }

private val SMALL_PHOTO = 88.dp
private val REGION_HEIGHT = 210.dp
private const val MAP_HEIGHT = 130f

/** Farther apart than this, it is hardly the same animal. */
private const val SAME_PLACE_KM = 1.0
private val hourAndMinute = DateTimeFormatter.ofPattern("HH:mm")
