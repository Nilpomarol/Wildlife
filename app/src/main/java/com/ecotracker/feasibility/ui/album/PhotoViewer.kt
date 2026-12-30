package com.wildlife.feasibility.ui.album

import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** Photos on the whole screen, one at a time, which two fingers enlarge. */
@Composable
fun PhotoViewer(
    urls: List<String>, description: String, onClose: () -> Unit, start: Int = 0, credit: @Composable () -> Unit = {},
) = WholePage(onClose) {
    WholePhotos(urls, description, onClose, start, credit)
}

@Composable
internal fun WholePhotos(
    urls: List<String>, description: String, onClose: () -> Unit, start: Int = 0, credit: @Composable () -> Unit = {},
) = Box(Modifier.fillMaxSize().background(AlbumTheme.colors.page)) {
    val pager = rememberPagerState(start) { urls.size }
    HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
        WholePhoto(
            urls[page],
            if (urls.size == 1) description else stringResource(R.string.sighting_photo, page + 1, urls.size),
        )
    }
    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        IconCircle(AlbumIcons.Close, stringResource(R.string.close), onClose, Modifier.padding(WildlifeSpacing.Small), floating = true)
        Box(Modifier.align(Alignment.BottomStart).background(AlbumTheme.colors.page.copy(alpha = 0.8f))) { credit() }
        PageDots(urls.size, { pager.currentPage + pager.currentPageOffsetFraction }, Modifier.align(Alignment.BottomCenter).padding(WildlifeSpacing.Screen))
    }
}

@Composable
private fun WholePhoto(url: String, description: String) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var moved by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier.fillMaxSize().clipToBounds().pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                do {
                    val event = awaitPointerEvent()
                    // One finger on a photo that is not enlarged goes to the next one.
                    if (zoom > 1f || event.changes.count { it.pressed } > 1) {
                        zoom = (zoom * event.calculateZoom()).coerceIn(1f, MOST_ZOOM)
                        val pan = event.calculatePan()
                        val x = size.width * (zoom - 1) / 2
                        val y = size.height * (zoom - 1) / 2
                        moved = Offset((moved.x + pan.x).coerceIn(-x, x), (moved.y + pan.y).coerceIn(-y, y))
                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                    }
                } while (event.changes.any { it.pressed })
            }
        },
    ) {
        val look = Modifier.fillMaxSize().graphicsLayer {
            scaleX = zoom
            scaleY = zoom
            translationX = moved.x
            translationY = moved.y
        }
        // The one that is already on the phone, until the large one arrives.
        AsyncImage(url, description, look, contentScale = ContentScale.Fit)
        val large = url.replace("/medium.", "/large.")
        if (large != url) AsyncImage(large, null, look, contentScale = ContentScale.Fit)
    }
}

private const val MOST_ZOOM = 5f

/** Something on the whole screen, also behind the clock and the camera, that Back closes. */
@Composable
internal fun WholePage(onClose: () -> Unit, content: @Composable () -> Unit) =
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val view = LocalView.current
        val light = AlbumTheme.colors.page.luminance() > 0.5f
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN)
            if (Build.VERSION.SDK_INT >= 28) window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            WindowCompat.getInsetsController(window, view).run {
                isAppearanceLightStatusBars = light
                isAppearanceLightNavigationBars = light
            }
        }
        content()
    }
