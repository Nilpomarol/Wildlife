package com.wildlife.feasibility.ui.album

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumMotion
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The photos of one area. [point] is its middle, never an exact place. */
@Immutable
data class MapPhoto(
    val point: GeoPoint,
    val photoUrl: String?,
    val group: String,
    val count: Int,
    /** True when iNaturalist publishes only a wide area for all of them. */
    val wide: Boolean,
)

/**
 * A map that can be moved and enlarged, with the user's photos on it. The ones that would cover
 * each other are one group with a count.
 *
 * @param photos one for each area. In a group, the first one is the one that shows.
 * @param groupText what a screen reader says for a group.
 * @param onOpen opens a group. It returns false to look closer instead, and that is only possible
 *   when the group still has somewhere to split.
 * @param covered how much of its top is under something else, such as the clock. No photo starts there.
 */
@Composable
fun PhotoMap(
    photos: List<MapPhoto>,
    description: String,
    groupText: @Composable (List<MapPhoto>) -> String,
    onOpen: (group: List<MapPhoto>, canSplit: Boolean) -> Boolean,
    modifier: Modifier = Modifier,
    covered: Dp = 0.dp,
) = BoxWithConstraints(modifier.clipToBounds()) {
    val size = with(LocalDensity.current) { Size(maxWidth.toPx(), maxHeight.toPx()) }
    val high = maxHeight.value
    val free = 1 - covered / maxHeight
    fun around(group: List<MapPhoto>, least: Float) =
        MapWindow.around(group.map(MapPhoto::point), size.width / (size.height * free), least).under(free).limited()
    val whole = remember(photos, size, free) { if (photos.isEmpty()) MapWindow.World else around(photos, WHOLE_DEGREES) }
    // Null until the user moves it.
    var moved by rememberSaveable(stateSaver = MapWindowSaver) { mutableStateOf<MapWindow?>(null) }
    val window = { moved ?: whole }
    val scope = rememberCoroutineScope()
    var moving by remember { mutableStateOf<Job?>(null) }
    fun move(to: MapWindow) {
        val from = window()
        moving?.cancel()
        moving = scope.launch { animate(0f, 1f, animationSpec = tween(AlbumMotion.MAP_MOVE_MS)) { part, _ -> moved = from.towards(to, part) } }
    }

    // In steps, so that a slow pinch does not change the groups all the time.
    val step by remember(whole) { derivedStateOf { (log2(window().degreesHigh) * STEPS).roundToInt() } }
    val groups = remember(photos, whole, step) { grouped(photos, high / 2f.pow(step / STEPS), whole.narrow) }
    LandMap(
        window(), description,
        Modifier.fillMaxSize().pointerInput(whole, size) {
            detectTransformGestures { at, pan, zoom, _ ->
                moving?.cancel()
                moved = window().moved(at, pan, zoom, size)
            }
        },
        // Not the ones inside a group, whose photo is somewhere else.
        zones = remember(groups) { groups.filter { it.all(MapPhoto::wide) }.map { it.first().point } },
    )
    // The first ones are the largest, and stay on top.
    for (group in groups.asReversed()) key(group.first().point) {
        val point = group.first().point
        Marker(
            group, groupText(group),
            Modifier.offset {
                val at = Projection(window(), size).offset(point.longitude, point.latitude)
                val half = MARKER.toPx() / 2
                IntOffset((at.x - half).roundToInt(), (at.y - half).roundToInt())
            },
        ) {
            val split = canSplit(group, high, whole.narrow)
            if (!onOpen(group, split) && split) {
                move(around(group, MapWindow.CLOSEST).copy(parallel = whole.parallel))
            }
        }
    }
    val middle = Offset(size.width / 2, size.height / 2)
    Column(
        Modifier
            .align(Alignment.BottomEnd)
            .padding(WildlifeSpacing.Card)
            .background(AlbumTheme.colors.surface, AlbumShapes.Control),
    ) {
        IconCircle(AlbumIcons.Plus, stringResource(R.string.map_closer), { move(window().moved(middle, Offset.Zero, ZOOM, size)) })
        IconCircle(AlbumIcons.Minus, stringResource(R.string.map_further), { move(window().moved(middle, Offset.Zero, 1 / ZOOM, size)) })
        IconCircle(AlbumIcons.Compass, stringResource(R.string.map_whole), { move(whole) })
    }
}

@Composable
private fun Marker(group: List<MapPhoto>, text: String, modifier: Modifier, onOpen: () -> Unit) {
    val colors = AlbumTheme.colors
    val first = group.first()
    val count = group.sumOf(MapPhoto::count)
    Box(
        modifier
            .size(MARKER)
            .clickable(role = Role.Button, onClick = onOpen)
            .clearAndSetSemantics {
                contentDescription = text
                role = Role.Button
                onClick { onOpen(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        UserPhoto(
            first.photoUrl, first.group,
            Modifier
                .size(46.dp)
                .shadow(AlbumDimens.CardElevation, AlbumShapes.Card)
                .background(colors.card, AlbumShapes.Card)
                .padding(3.dp)
                .clip(AlbumShapes.CardPhoto),
        )
        if (count > 1) {
            Text(
                String.format(Locale.ROOT, "%d", count),
                Modifier
                    .align(Alignment.BottomEnd)
                    .background(colors.cardNumber, CircleShape)
                    .padding(horizontal = 6.dp, vertical = 1.dp),
                style = AlbumTheme.type.credit,
                color = colors.card,
            )
        }
    }
}

/** Joins each area to the first group closer than [APART] dp. [scale] is in dp per degree of latitude. */
internal fun grouped(photos: List<MapPhoto>, scale: Float, narrow: Float): List<List<MapPhoto>> {
    val groups = mutableListOf<MutableList<MapPhoto>>()
    for (photo in photos) {
        groups.firstOrNull { it.first().dpTo(photo, scale, narrow) < APART }?.add(photo) ?: groups.add(mutableListOf(photo))
    }
    return groups
}

/** False when its areas would still cover each other on the closest map. */
private fun canSplit(group: List<MapPhoto>, high: Float, narrow: Float) =
    group.any { it.dpTo(group.first(), high / MapWindow.CLOSEST, narrow) >= APART }

private fun MapPhoto.dpTo(other: MapPhoto, scale: Float, narrow: Float) = hypot(
    (point.longitude - other.point.longitude) * narrow, point.latitude - other.point.latitude,
) * scale

/** What was under the fingers stays under them. */
private fun MapWindow.moved(at: Offset, pan: Offset, zoom: Float, size: Size): MapWindow {
    val held = Projection(this, size).place(at)
    val next = copy(degreesHigh = degreesHigh / zoom).limited()
    val now = Projection(next, size).place(at + pan)
    return next.copy(
        center = GeoPoint(
            next.center.longitude + held.longitude - now.longitude, next.center.latitude + held.latitude - now.latitude,
        ),
    ).limited()
}

/** The same area in only the lower part of the map, which is [free] of its height. */
private fun MapWindow.under(free: Float): MapWindow {
    val high = degreesHigh / free
    return copy(center = center.copy(latitude = center.latitude + (high - degreesHigh) / 2), degreesHigh = high)
}

private fun MapWindow.limited() = copy(
    center = GeoPoint(center.longitude.coerceIn(-180f, 180f), center.latitude.coerceIn(-85f, 85f)),
    degreesHigh = degreesHigh.coerceIn(MapWindow.CLOSEST, MapWindow.World.degreesHigh),
)

private fun MapWindow.towards(to: MapWindow, part: Float): MapWindow {
    fun between(a: Float, b: Float) = a + (b - a) * part
    return copy(
        center = GeoPoint(between(center.longitude, to.center.longitude), between(center.latitude, to.center.latitude)),
        degreesHigh = degreesHigh * (to.degreesHigh / degreesHigh).pow(part),
        parallel = between(parallel, to.parallel),
    )
}

private val MapWindowSaver = listSaver<MapWindow?, Float>(
    { it?.run { listOf(center.longitude, center.latitude, degreesHigh, parallel) }.orEmpty() },
    { if (it.isEmpty()) null else MapWindow(GeoPoint(it[0], it[1]), it[2], it[3]) },
)

/** The photo and the count over its corner. */
private val MARKER = 56.dp

/** Closer than this, two photos are one group. */
private const val APART = 50f

/** The least that shows at first, even if all the photos are from one place. */
private const val WHOLE_DEGREES = 4f
private const val STEPS = 3f
private const val ZOOM = 1.8f
