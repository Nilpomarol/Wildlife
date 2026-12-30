package com.wildlife.feasibility.ui.album

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.MapTiles
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import kotlin.coroutines.resume
import kotlin.math.roundToInt
import kotlinx.coroutines.suspendCancellableCoroutine
import org.maplibre.android.maps.Style
import org.maplibre.android.snapshotter.MapSnapshotter

/**
 * A small still map of some places, and a [note] about how exact it is. Touching it opens the same
 * map on the whole screen, to move it.
 *
 * @param around what has to be inside the map.
 */
@Composable
fun AreaMap(
    marks: MapMarks, description: String, note: String, modifier: Modifier = Modifier,
    around: List<GeoPoint> = marks.own.keys.toList() + marks.zones,
) = Column(modifier) {
    StillMap(marks, description, note, around, Modifier.padding(horizontal = WildlifeSpacing.Screen).clip(AlbumShapes.Card))
    Column(Modifier.padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Small)) { MapNote(marks, note) }
}

/** Only the map of [AreaMap], for a panel with its own text. */
@Composable
fun StillMap(marks: MapMarks, description: String, note: String, around: List<GeoPoint>, modifier: Modifier = Modifier) {
    var open by rememberSaveable { mutableStateOf(false) }
    MapPicture(description, { open = true }, modifier, AlbumTheme.colors.map.land) { width ->
        val window = remember(around, width) { MapWindow.around(around, width, MAP_HEIGHT) }
        // The ones of the app, so that it is there at once and with no internet.
        mapStyle(marks, MapTiles.WORLD_ZOOM, window.insideWorld(MAP_HEIGHT).corner(width, MAP_HEIGHT)) to window
    }
    // Asked here, because inside a dialog it is 0.
    val bottom = WindowInsets.navigationBars.asPaddingValues()
    if (open) WholePage({ open = false }) {
        WholeMap(marks, description, note, around, Modifier.padding(bottom)) { open = false }
    }
}

/** The world with the regions as they stand, which opens their page. Its key is over it, or under it with large text. */
@Composable
fun RegionsPicture(regions: List<RegionOnMap>, description: String, onOpen: () -> Unit, modifier: Modifier = Modifier) = Column(modifier) {
    val colors = AlbumTheme.colors
    val under = LocalDensity.current.fontScale >= LARGE_TEXT
    MapPicture(
        description, onOpen, Modifier.clip(AlbumShapes.Card), colors.map.sea, WORLD_HEIGHT,
        over = { if (!under) SmallRegionsKey(Modifier.align(Alignment.BottomEnd)) },
    ) { width ->
        // At zoom 0 the world is a little wider than a phone, and the library draws nothing further.
        remember(regions, colors) { regionsStyle(colors, regions) } to
            // A little lower, so that the key covers sea and not Australia.
            remember(width) { MapWindow.around(WORLD, width, WORLD_HEIGHT).run { copy(zoom = maxOf(zoom, 0f)) }.movedDown(10f) }
    }
    if (under) RegionsKey(Modifier.padding(top = WildlifeSpacing.Small))
}

/** [RegionsKey] in a corner of a small map: of the steps, only the first and the last have their number. */
@Composable
private fun SmallRegionsKey(modifier: Modifier) {
    val colors = AlbumTheme.colors
    Column(
        modifier.padding(WildlifeSpacing.Small).background(colors.surface, AlbumShapes.Card)
            .padding(horizontal = WildlifeSpacing.Small, vertical = WildlifeSpacing.Micro),
    ) {
        Row(Modifier, Arrangement.spacedBy(WildlifeSpacing.Micro), Alignment.CenterVertically) {
            Text("0", style = AlbumTheme.type.credit)
            (listOf(colors.map.land) + colors.map.found).forEach { Swatch(it, colors.map.border) }
            Text("${FOUND_STEPS.last()}+ " + stringResource(R.string.regions_key_species), style = AlbumTheme.type.credit)
        }
        Row(Modifier, Arrangement.spacedBy(WildlifeSpacing.Small)) {
            KeyMark(R.string.icons, colors.iconFrame, AlbumTheme.type.credit)
            KeyMark(R.string.essentials, colors.essentialFrame, AlbumTheme.type.credit)
        }
    }
}

/** What the colours and the edges of the regions mean, on the map of the regions and on the home. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegionsKey(modifier: Modifier = Modifier) {
    val colors = AlbumTheme.colors
    Column(modifier, Arrangement.spacedBy(WildlifeSpacing.Micro)) {
        val steps = listOf(0 to colors.map.land) + FOUND_STEPS.zip(colors.map.found)
        FlowRow(Modifier.semantics(mergeDescendants = true) {}, Arrangement.spacedBy(WildlifeSpacing.Small)) {
            for ((from, color) in steps) Row(Modifier, Arrangement.spacedBy(WildlifeSpacing.Micro), Alignment.CenterVertically) {
                Swatch(color, colors.map.border)
                Text(if (from == 0) "0" else "$from+", style = AlbumTheme.type.small)
            }
            Text(stringResource(R.string.regions_key_species), style = AlbumTheme.type.small)
        }
        FlowRow(Modifier, Arrangement.spacedBy(WildlifeSpacing.Card)) {
            KeyMark(R.string.icons, colors.iconFrame)
            KeyMark(R.string.essentials, colors.essentialFrame)
        }
    }
}

@Composable
private fun KeyMark(text: Int, frame: Color, style: TextStyle = AlbumTheme.type.small) =
    Row(Modifier.semantics(mergeDescendants = true) {}, Arrangement.spacedBy(WildlifeSpacing.Micro), Alignment.CenterVertically) {
        Swatch(AlbumTheme.colors.map.land, frame, AlbumDimens.FrameMarkSmall)
        Text(stringResource(text), style = style)
    }

/** A small piece of a region: its colour and its edge. */
@Composable
internal fun Swatch(color: Color, edge: Color, width: Dp = 1.dp) =
    Box(Modifier.size(16.dp, 12.dp).background(color, AlbumShapes.Photo).border(width, edge, AlbumShapes.Photo))

/** A map that does not move, and opens something. [map] gives its style and what it shows, for a width in dp. */
@Composable
private fun MapPicture(
    description: String, onOpen: () -> Unit, modifier: Modifier, empty: Color, height: Float = MAP_HEIGHT,
    over: @Composable BoxScope.() -> Unit = {},
    map: @Composable (width: Float) -> Pair<String, MapWindow>,
) = BoxWithConstraints(
    modifier.fillMaxWidth().height(height.dp).background(empty)
        .clickable(onClickLabel = stringResource(R.string.map_open), role = Role.Button, onClick = onOpen)
        .semantics { contentDescription = description },
) {
    val (style, window) = map(maxWidth.value)
    Crossfade(stillMap(style, window, maxWidth.value, height), label = "map") {
        if (it != null) Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
    MapCredit(Modifier.align(Alignment.BottomStart))
    over()
    Box(
        Modifier.align(Alignment.TopEnd).padding(WildlifeSpacing.Small).size(WildlifeSpacing.Large).background(AlbumTheme.colors.surface, CircleShape),
        Alignment.Center,
    ) { Icon(AlbumIcons.Whole, null, Modifier.size(AlbumDimens.SmallIcon), tint = AlbumTheme.colors.ink) }
}

@Composable
internal fun WholeMap(marks: MapMarks, description: String, note: String, around: List<GeoPoint>, noteModifier: Modifier = Modifier, onClose: () -> Unit) =
    Column(Modifier.fillMaxSize().background(AlbumTheme.colors.page)) {
        Box(Modifier.weight(1f)) {
            WildlifeMap(
                mapStyle(marks), description, remember(around) { { width, height -> MapWindow.around(around, width, height, WHOLE_CLOSEST) } },
                Modifier.fillMaxSize(), locate = true, top = AlbumDimens.Target + WildlifeSpacing.Screen,
            )
            IconCircle(
                AlbumIcons.Close, stringResource(R.string.close), onClose,
                Modifier.statusBarsPadding().padding(WildlifeSpacing.Small), floating = true,
            )
        }
        Column(noteModifier.padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Card)) { MapNote(marks, note) }
    }

/** What each mark is, when there is more than one kind, and how exact they are. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MapNote(marks: MapMarks, note: String) {
    val colors = AlbumTheme.colors
    if (marks.common.isNotEmpty()) FlowRow(
        Modifier.padding(bottom = WildlifeSpacing.Micro),
        Arrangement.spacedBy(WildlifeSpacing.Screen), Arrangement.spacedBy(WildlifeSpacing.Micro),
    ) {
        if (marks.own.isNotEmpty()) Key(stringResource(R.string.map_key_own)) { OwnMark() }
        Key(stringResource(R.string.map_key_others)) {
            Row(Modifier, Arrangement.spacedBy(WildlifeSpacing.Micro), Alignment.CenterVertically) {
                colors.map.seen.forEachIndexed { i, color -> Box(Modifier.size((8 + i).dp).background(color, CircleShape)) }
            }
        }
    }
    Text(note, style = AlbumTheme.type.small, color = colors.inkSoft)
}

@Composable
private fun Key(text: String, mark: @Composable () -> Unit) = Row(
    Modifier.semantics(mergeDescendants = true) {}, Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
) {
    mark()
    Text(text, style = AlbumTheme.type.small)
}

/** The star of the user, as it is on the map. */
@Composable
private fun OwnMark() {
    val colors = AlbumTheme.colors
    val density = LocalDensity.current.density
    Image(remember(colors, density) { mapImages(colors, density).getValue(OWN_STAR) }.asImageBitmap(), null, Modifier.size(AlbumDimens.SmallIcon))
}

@Composable
internal fun mapStyle(marks: MapMarks, closest: Int = MapTiles.CLOSEST_ZOOM, credit: GeoPoint? = null): String {
    val colors = AlbumTheme.colors.map
    val english = appLocale().language == "en"
    return remember(marks, colors, english, closest, credit) { mapStyle(colors, marks, english, closest, credit) }
}

/** The last ones, so that coming back to a page does not draw its map again. */
private val drawnMaps = LruCache<List<Any>, Bitmap>(3)

/** A picture of the map, or null until it is drawn. */
@Composable
private fun stillMap(style: String, window: MapWindow, width: Float, height: Float): Bitmap? {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val colors = AlbumTheme.colors
    if (LocalInspectionMode.current || !mapsWork(context)) return null
    val key = listOf(style, window, width, height)
    return produceState(drawnMaps[key], key) {
        val options = MapSnapshotter.Options(width.roundToInt(), height.roundToInt())
            .withPixelRatio(density).withLogo(false).withAttribution(false)
            .withStyleBuilder(Style.Builder().fromJson(style)).withCameraPosition(window.camera())
        value = drawnMaps[key] ?: suspendCancellableCoroutine { next ->
            val drawing = MapSnapshotter(context, options)
            // Not in the style builder, where version 13 crashes: it adds them before it is ready.
            mapImages(colors, density).forEach { (name, image) -> drawing.addImage(name, image, false) }
            drawing.start({ next.resume(it.bitmap) }, { next.resume(null) })
            next.invokeOnCancellation { drawing.cancel() }
        }?.also { drawnMaps.put(key, it) }
    }.value
}

internal const val MAP_HEIGHT = 200f
private const val WORLD_HEIGHT = 320f
/** On the whole screen it begins a little closer. */
private const val WHOLE_CLOSEST = 7.6f
