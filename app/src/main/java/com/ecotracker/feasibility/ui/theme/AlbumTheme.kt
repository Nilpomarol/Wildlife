package com.wildlife.feasibility.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration

private data class AlbumPage(val colors: AlbumColors, val dark: Boolean)

private val LocalAlbumPage = staticCompositionLocalOf { AlbumPage(albumColors(null, dark = false), dark = false) }
private val LocalAlbumType = staticCompositionLocalOf { albumTypography(compact = false) }

/** Reads the Àlbum colours and text styles inside [AlbumTheme]. */
object AlbumTheme {
    val colors: AlbumColors
        @Composable @ReadOnlyComposable get() = LocalAlbumPage.current.colors
    val type: AlbumTypography
        @Composable @ReadOnlyComposable get() = LocalAlbumType.current
}

/** The region that gives its colours to the pages that are about none: `docs/style.md` §3.2. */
val LocalAppRegion = staticCompositionLocalOf<String?> { null }

/**
 * The look of every screen: `docs/style.md`.
 *
 * @param regionKey for a page about one region. The others have the colours of [LocalAppRegion].
 */
@Composable
fun AlbumTheme(
    regionKey: String? = null,
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val compact = LocalConfiguration.current.smallestScreenWidthDp < COMPACT_WIDTH_DP
    CompositionLocalProvider(LocalAlbumType provides remember(compact) { albumTypography(compact) }) {
        AlbumPageColors(albumColors(regionKey ?: LocalAppRegion.current, dark), dark, content)
    }
}

/** Gives everything inside it the page and landscape colours of one region. */
@Composable
fun RegionTheme(regionKey: String?, content: @Composable () -> Unit) {
    val dark = LocalAlbumPage.current.dark
    AlbumPageColors(albumColors(regionKey, dark), dark, content)
}

/** The colours of another region, for something that shows several, such as the map. */
@Composable
@ReadOnlyComposable
fun regionColors(regionKey: String): AlbumColors = albumColors(regionKey, LocalAlbumPage.current.dark)

/** A finished page of Essentials or Icons. */
@Composable
fun CompletedPageTheme(content: @Composable () -> Unit) {
    val page = LocalAlbumPage.current
    AlbumPageColors(page.colors.completedPage(page.dark), dark = true, content)
}

/** A page of a celebration, the same in both themes. */
@Composable
internal fun CelebrationTheme(colors: AlbumColors, content: @Composable () -> Unit) = AlbumPageColors(colors, dark = false, content)

@Composable
private fun AlbumPageColors(colors: AlbumColors, dark: Boolean, content: @Composable () -> Unit) {
    val type = AlbumTheme.type
    MaterialTheme(
        colorScheme = remember(colors, dark) { colors.asMaterial(dark) },
        typography = remember(type) { type.asMaterial() },
        shapes = AlbumMaterialShapes,
    ) {
        CompositionLocalProvider(
            LocalAlbumPage provides AlbumPage(colors, dark),
            LocalContentColor provides colors.ink,
            LocalTextStyle provides type.body,
            content = content,
        )
    }
}

private fun AlbumColors.asMaterial(dark: Boolean) = (if (dark) darkColorScheme() else lightColorScheme()).copy(
    primary = button,
    onPrimary = onButton,
    primaryContainer = surface,
    onPrimaryContainer = ink,
    secondary = number,
    onSecondary = page,
    secondaryContainer = surface,
    onSecondaryContainer = ink,
    tertiary = accent,
    onTertiary = page,
    background = page,
    onBackground = ink,
    surface = page,
    onSurface = ink,
    surfaceVariant = surface,
    onSurfaceVariant = inkSoft,
    surfaceTint = page,
    surfaceContainerLowest = surface,
    surfaceContainerLow = surface,
    surfaceContainer = surface,
    surfaceContainerHigh = surface,
    surfaceContainerHighest = surface,
    outline = inkSoft,
    outlineVariant = line,
)

private const val COMPACT_WIDTH_DP = 400
