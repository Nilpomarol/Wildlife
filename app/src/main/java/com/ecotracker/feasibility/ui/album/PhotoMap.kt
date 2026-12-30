package com.wildlife.feasibility.ui.album

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** The photos of one area. [point] is its middle, never an exact place. */
@Immutable
data class MapPhoto(
    val point: GeoPoint,
    val photoUrl: String?,
    val group: String,
    val count: Int,
    /** True when iNaturalist publishes only a wide area for all of them. */
    val wide: Boolean,
    /** The name of the place, if it is known. */
    val place: String? = null,
)

/**
 * A map that can be moved and enlarged, with the user's photos on it. The photos that would cover
 * each other are one group with a count, and the name of the place is under them where it fits.
 *
 * @param photos one for each area. In a group, the first one is the one that shows.
 * @param groupText what a screen reader says for a group.
 * @param onOpen opens a group. It returns false to look closer instead, and that is only possible
 *   when the group still has somewhere to split.
 * @param onVisible the areas inside the map, each time they change.
 * @param top what is over the map there.
 */
@Composable
fun PhotoMap(
    photos: List<MapPhoto>,
    description: String,
    groupText: @Composable (List<MapPhoto>) -> String,
    onOpen: (group: List<MapPhoto>, canSplit: Boolean) -> Boolean,
    modifier: Modifier = Modifier,
    onVisible: (Set<GeoPoint>) -> Unit = {},
    top: Dp = 0.dp,
    bottom: Dp = 0.dp,
) = WildlifeMap(
    mapStyle(remember(photos) { MapMarks(zones = photos.filter(MapPhoto::wide).map(MapPhoto::point), photos = photos.map(MapPhoto::point)) }),
    description,
    // The buttons and the names of the edges need some room too.
    remember(photos, top) { { width, height -> around(photos, width, height, top.value, MapWindow.PLACE) } },
    modifier, locate = true, top = top, bottom = bottom,
) { state ->
    val tell by rememberUpdatedState(onVisible)
    LaunchedEffect(photos, state) {
        snapshotFlow {
            val shown = state.size.toRect()
            photos.map(MapPhoto::point).filterTo(HashSet()) { shown.contains(state.offset(it)) }.takeUnless { shown.isEmpty }
        }.collect { if (it != null) tell(it) }
    }

    // In steps, so that a slow pinch does not change the groups all the time.
    val step by remember(state) { derivedStateOf { (state.window.zoom * STEPS).roundToInt() } }
    val groups = remember(photos, step) { grouped(photos, step / STEPS) }
    val named = remember(groups, step) { named(groups, step / STEPS) }
    val density = LocalDensity.current.density
    // The first ones are the largest, and stay on top.
    for (group in groups.asReversed()) key(group.first().point) {
        Marker(state, group, groupText(group), group.first().place.takeIf { group in named }) {
            val split = canSplit(group)
            if (!onOpen(group, split) && split) {
                state.move(around(group, state.size.width / density, state.size.height / density, top.value, MapWindow.CLOSEST))
            }
        }
    }
}

private fun around(photos: List<MapPhoto>, width: Float, height: Float, top: Float, closest: Float): MapWindow {
    val points = photos.map(MapPhoto::point)
    val window = MapWindow.around(points, width - MARKER.value, (height - top - 2 * MARKER.value).coerceAtLeast(MARKER.value), closest)
    // In the middle of the part that nothing covers.
    return window.movedDown(-top / 2)
}

@Composable
private fun Marker(state: MapState, group: List<MapPhoto>, text: String, name: String?, onOpen: () -> Unit) {
    val colors = AlbumTheme.colors
    val first = group.first()
    val count = group.sumOf(MapPhoto::count)
    if (name != null) MapName(
        name, Modifier.over(state, first.point, NAME_WIDTH).offset(y = NAME_WIDTH / 2 + MARKER / 2 - 2.dp).width(NAME_WIDTH),
    )
    Box(
        Modifier
            .over(state, first.point, MARKER)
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
                .size(PHOTO)
                .shadow(AlbumDimens.CardElevation, AlbumShapes.Card)
                .background(colors.map.ownEdge, AlbumShapes.Card)
                .border(AlbumDimens.FrameMark, colors.map.ownEdge, AlbumShapes.Card)
                .padding(AlbumDimens.FrameMark)
                .clip(AlbumShapes.Photo),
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

/** A name on the map, with an edge so that it can be read on anything. What it names says it to screen readers. */
@Composable
private fun MapName(name: String, modifier: Modifier) = Box(modifier.clearAndSetSemantics {}, Alignment.TopCenter) {
    val colors = AlbumTheme.colors.map
    val edge = with(LocalDensity.current) { 3.dp.toPx() }
    val style = AlbumTheme.type.label.copy(textAlign = TextAlign.Center)
    Text(name, style = style.copy(drawStyle = Stroke(edge, join = StrokeJoin.Round)), color = colors.halo, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Text(name, style = style, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** Joins each area to the first group closer than [APART] dp. */
internal fun grouped(photos: List<MapPhoto>, zoom: Float): List<List<MapPhoto>> {
    val groups = mutableListOf<MutableList<MapPhoto>>()
    for (photo in photos) {
        groups.firstOrNull { it.first().to(photo, zoom).getDistance() < APART }?.add(photo) ?: groups.add(mutableListOf(photo))
    }
    return groups
}

/** The groups with room for a name under them, the largest first. */
internal fun named(groups: List<List<MapPhoto>>, zoom: Float): Set<List<MapPhoto>> {
    val named = mutableSetOf<List<MapPhoto>>()
    for (group in groups) {
        // Only when all of it is in one place.
        if (group.map(MapPhoto::place).distinct().singleOrNull() == null) continue
        val free = groups.all { other ->
            val (x, y) = group.first().to(other.first(), zoom)
            // Its photo is over the name, or its name is over this one.
            other === group || !(abs(x) < (NAME_WIDTH + MARKER).value / 2 && y in 0f..(MARKER + NAME_HEIGHT).value) &&
                !(other in named && abs(x) < NAME_WIDTH.value && abs(y) < NAME_HEIGHT.value) &&
                !(other in named && abs(x) < (NAME_WIDTH + MARKER).value / 2 && -y in 0f..(MARKER + NAME_HEIGHT).value)
        }
        if (free) named += group
    }
    return named
}

/** False when its areas would still cover each other on the closest map. */
private fun canSplit(group: List<MapPhoto>) =
    group.any { it.to(group.first(), MapWindow.CLOSEST).getDistance() >= APART }

/** How far another one is on the screen, in dp. */
private fun MapPhoto.to(other: MapPhoto, zoom: Float): Offset = Projection(MapWindow(point, zoom), Size.Zero, 1f).offset(other.point)

/** The photo and the count over its corner. */
private val MARKER = 58.dp
private val PHOTO = 48.dp
private val NAME_WIDTH = 104.dp
private val NAME_HEIGHT = 20.dp

/** Closer than this, two photos are one group. */
private const val APART = 52f
private const val STEPS = 3f
