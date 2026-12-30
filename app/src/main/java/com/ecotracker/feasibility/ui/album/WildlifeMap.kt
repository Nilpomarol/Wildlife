package com.wildlife.feasibility.ui.album

import android.content.Context
import android.graphics.Bitmap
import android.location.Location
import android.view.View
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.wildlife.feasibility.MapTiles
import com.wildlife.feasibility.PhoneLocation
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumFixedColors
import com.wildlife.feasibility.ui.theme.AlbumMotion
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.module.http.HttpRequestUtil
import org.maplibre.android.offline.OfflineManager
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Point

/** What a movable map shows. It begins with [whole] and keeps it until the user moves it. */
@Stable
class MapState internal constructor(whole: MapWindow, moved: MapWindow?) {
    var whole by mutableStateOf(whole)
        internal set
    internal var moved by mutableStateOf(moved)
    internal var size by mutableStateOf(Size.Zero)
    internal var density = 1f
    internal var map by mutableStateOf<MapLibreMap?>(null)
    val window: MapWindow get() = (moved ?: whole).insideWorld(size.height / density)

    /** Where a place is now, in pixels from the corner of the map. */
    fun offset(point: GeoPoint): Offset = Projection(window, size, density).offset(point)

    fun move(to: MapWindow) {
        val near = to.copy(zoom = to.zoom.coerceIn(MapWindow.WIDEST, MapWindow.CLOSEST))
        val map = map
        if (map == null) moved = near else map.animateCamera(CameraUpdateFactory.newCameraPosition(near.camera()), AlbumMotion.MAP_MOVE_MS)
    }

    internal fun follow(map: MapLibreMap) {
        val camera = map.cameraPosition
        val target = camera.target ?: return
        val now = MapWindow(GeoPoint(target.longitude.toFloat(), target.latitude.toFloat()), camera.zoom.toFloat())
        moved = now.takeUnless { it.isNear(whole.insideWorld(size.height / density)) }
    }
}

internal fun MapWindow.camera(): CameraPosition = CameraPosition.Builder()
    .target(LatLng(center.latitude.toDouble(), center.longitude.toDouble())).zoom(zoom.toDouble()).build()

/** Where the user left it, which is read only when it has to be kept. */
private fun mapStateSaver(whole: MapWindow) = listSaver<MapState, Float>(
    { it.moved?.run { listOf(center.longitude, center.latitude, zoom) }.orEmpty() },
    { MapState(whole, if (it.isEmpty()) null else MapWindow(GeoPoint(it[0], it[1]), it[2])) },
)

/**
 * A map that moves with one or two fingers, and the buttons that do the same.
 *
 * @param style what [mapStyle] or [regionsStyle] give.
 * @param whole what it begins with, for its size in dp. The button of the whole map goes back to it.
 * @param locate true to show where the phone is, and the button that goes there. It asks for the
 *   permission only then, and the place does not leave the phone.
 * @param onRegion called with the region that is touched, or null for none.
 * @param selected the region with an edge around it.
 * @param top what is over the map there. The buttons go under it.
 * @param marks what the app draws over the map. They must follow [MapState.offset].
 */
@Composable
fun WildlifeMap(
    style: String,
    description: String,
    whole: (width: Float, height: Float) -> MapWindow,
    modifier: Modifier = Modifier,
    locate: Boolean = false,
    onRegion: ((String?) -> Unit)? = null,
    selected: String? = null,
    top: Dp = 0.dp,
    /** What covers its lower edge there. */
    bottom: Dp = 0.dp,
    marks: @Composable BoxScope.(MapState) -> Unit = {},
) = BoxWithConstraints(modifier.clipToBounds().background(AlbumTheme.colors.map.land)) {
    val width = maxWidth.value
    val height = maxHeight.value
    val start = remember(whole, width, height) { whole(width, height) }
    val state = rememberSaveable(saver = mapStateSaver(start)) { MapState(start, null) }
    state.density = LocalDensity.current.density
    SideEffect {
        state.whole = start
        state.size = Size(width * state.density, height * state.density)
    }
    Native(state, style, description, onRegion, selected, bottom)
    marks(state)
    val phone = if (locate) PhonePlace(state) else null
    Column(
        Modifier.align(Alignment.TopEnd).padding(top = top).padding(WildlifeSpacing.Card).background(AlbumTheme.colors.surface, AlbumShapes.Large),
    ) {
        fun closer(by: Float) = state.move(state.window.run { copy(zoom = zoom + by) })
        IconCircle(AlbumIcons.Plus, stringResource(R.string.map_closer), { closer(1f) })
        IconCircle(AlbumIcons.Minus, stringResource(R.string.map_further), { closer(-1f) })
        IconCircle(AlbumIcons.Whole, stringResource(R.string.map_whole), { state.move(state.whole) })
        if (phone != null) IconCircle(AlbumIcons.Locate, stringResource(R.string.map_locate), phone)
    }
    MapCredit(Modifier.align(Alignment.BottomStart).padding(bottom = bottom))
}

/** Asked for by the licence of the data. The whole of it is in the credits of the app. */
@Composable
internal fun MapCredit(modifier: Modifier = Modifier) = Text(
    stringResource(R.string.map_credit), modifier.padding(horizontal = WildlifeSpacing.Small, vertical = WildlifeSpacing.Micro),
    style = AlbumTheme.type.credit, color = AlbumTheme.colors.map.inkSoft,
)

/** Where the phone is, as a blue dot, and what its button does. */
@Composable
private fun BoxScope.PhonePlace(state: MapState): () -> Unit {
    val context = LocalContext.current
    var here by remember { mutableStateOf<GeoPoint?>(null) }
    LaunchedEffect(Unit) { here = withContext(Dispatchers.IO) { PhoneLocation.last(context)?.point() } }
    fun go() = PhoneLocation.read(context) { location ->
        if (location == null) Toast.makeText(context, R.string.map_locate_failed, Toast.LENGTH_LONG).show()
        else {
            here = location.point()
            state.move(MapWindow(location.point(), maxOf(state.window.zoom, PHONE_ZOOM)))
        }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { answers ->
        if (answers.values.any { it }) go() else Toast.makeText(context, R.string.map_locate_denied, Toast.LENGTH_LONG).show()
    }
    here?.let { place ->
        val description = stringResource(R.string.map_here)
        Box(
            Modifier.over(state, place, PHONE_DOT).size(PHONE_DOT).semantics { contentDescription = description }
                .background(AlbumFixedColors.Phone, CircleShape).border(AlbumDimens.FrameMark, AlbumTheme.colors.map.ownEdge, CircleShape),
        )
    }
    return { if (PhoneLocation.isAllowed(context)) go() else ask.launch(PhoneLocation.PERMISSIONS) }
}

private fun Location.point() = GeoPoint(longitude.toFloat(), latitude.toFloat())

/** Puts the middle of something as large as [size] over a place, while the map moves. */
internal fun Modifier.over(state: MapState, point: GeoPoint, size: Dp) = offset {
    val at = state.offset(point)
    val half = size.toPx() / 2
    IntOffset((at.x - half).roundToInt(), (at.y - half).roundToInt())
}

@Composable
private fun Native(
    state: MapState, style: String, description: String, onRegion: ((String?) -> Unit)?, selected: String?, bottom: Dp,
) {
    val context = LocalContext.current
    val colors = AlbumTheme.colors
    val say = Modifier.fillMaxSize().semantics { contentDescription = description }
    // The previews and the tests of the computer cannot draw it: they show the land and what is over it.
    if (LocalInspectionMode.current || !mapsWork(context)) return Box(say)

    val touched by rememberUpdatedState(onRegion)
    val view = remember {
        val options = MapLibreMapOptions.createFromAttributes(context)
            // As a part of the page, so that a sheet or a page that comes in can cover it.
            .textureMode(true)
            .camera(state.window.camera())
            .minZoomPreference(MapWindow.WIDEST.toDouble()).maxZoomPreference(MapWindow.CLOSEST.toDouble())
            .logoEnabled(false).attributionEnabled(false).compassEnabled(false)
            .rotateGesturesEnabled(false).tiltGesturesEnabled(false)
            .foregroundLoadColor(colors.map.land.toArgb())
        MapView(context, options).apply {
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            onCreate(null)
        }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(view, lifecycle) {
        var open = true
        view.getMapAsync { map ->
            if (!open) return@getMapAsync
            map.addOnCameraMoveListener { state.follow(map) }
            map.addOnCameraIdleListener { state.follow(map) }
            map.addOnMapClickListener { at ->
                val region = touched ?: return@addOnMapClickListener false
                region(map.queryRenderedFeatures(map.projection.toScreenLocation(at), REGIONS).firstOrNull()?.getStringProperty("region"))
                true
            }
            // What shows first is always inside the app.
            map.setPrefetchZoomDelta(3)
            state.map = map
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> view.onStart()
                Lifecycle.Event.ON_RESUME -> view.onResume()
                Lifecycle.Event.ON_PAUSE -> view.onPause()
                Lifecycle.Event.ON_STOP -> view.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            open = false
            state.map = null
            lifecycle.removeObserver(observer)
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) view.onPause()
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) view.onStop()
            view.onDestroy()
        }
    }
    AndroidView({ view }, say)

    val map = state.map ?: return
    // Only until the user moves it. The size changes with a sheet, for example.
    LaunchedEffect(map, state.whole) {
        if (state.moved == null) map.moveCamera(CameraUpdateFactory.newCameraPosition(state.whole.camera()))
    }
    var ready by remember(map) { mutableStateOf<Style?>(null) }
    val density = LocalDensity.current.density
    LaunchedEffect(map, style) {
        ready = null
        map.setStyle(styleBuilder(style, mapImages(colors, density))) { ready = it }
    }
    // The names leave the credit alone once the map stops.
    LaunchedEffect(ready, bottom) {
        val credit = ready?.getSourceAs<GeoJsonSource>(CREDIT) ?: return@LaunchedEffect
        snapshotFlow { state.window to state.size }.collectLatest { (window, size) ->
            delay(AlbumMotion.SWITCH_MS.toLong())
            val corner = window.corner(size.width / density, size.height / density - 2 * bottom.value)
            credit.setGeoJson(Point.fromLngLat(corner.longitude.toDouble(), corner.latitude.toDouble()))
        }
    }
    LaunchedEffect(ready, selected) {
        (ready?.getLayer(SELECTED) as? LineLayer)?.setFilter(Expression.eq(Expression.get("region"), Expression.literal(selected.orEmpty())))
    }
}

internal fun styleBuilder(style: String, images: Map<String, Bitmap>): Style.Builder =
    images.entries.fold(Style.Builder().fromJson(style)) { builder, (name, image) -> builder.withImage(name, image) }

private var works: Boolean? = null

/** Prepares the map library once. False where it cannot run. */
internal fun mapsWork(context: Context): Boolean = works ?: runCatching {
    MapLibre.getInstance(context.applicationContext)
    // The app answers it, also without internet.
    HttpRequestUtil.setOkHttpClient(MapTiles.get(context).client)
    MapLibre.setConnected(true)
    // The app keeps what has to be kept.
    OfflineManager.getInstance(context.applicationContext).setMaximumAmbientCacheSize(0, null)
}.isSuccess.also { works = it }

private val PHONE_DOT = 20.dp
/** Going to the phone comes at least as close as this. */
private const val PHONE_ZOOM = 8f
