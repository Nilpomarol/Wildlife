package com.wildlife.feasibility.ui.screens.collection

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.IconCircle
import com.wildlife.feasibility.ui.album.SpeciesRow
import com.wildlife.feasibility.ui.album.regionName
import com.wildlife.feasibility.ui.album.underlined
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumRegions
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** Finds a species by any of its names: `docs/style.md` §10.11. */
@Composable
fun SearchScreen(album: Album, albums: List<Album>, actions: CollectionActions, firstQuery: String = "") =
    AlbumTheme(album.regionKey) {
        var query by rememberSaveable { mutableStateOf(firstQuery) }
        val results = remember(query, album, albums) {
            if (query.isBlank()) null else searchAlbums(query, album, albums)
        }
        AlbumBackground {
            Column(Modifier.statusBarsPadding().imePadding()) {
                Row(
                    Modifier.padding(start = WildlifeSpacing.Micro, top = 8.dp, end = WildlifeSpacing.Screen, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconCircle(AlbumIcons.Back, stringResource(R.string.back), actions.onBack)
                    SearchField(query, { query = it }, searchIn(album.regionKey), Modifier.weight(1f))
                }
                LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
                    if (results == null) {
                        item {
                            Text(
                                stringResource(R.string.search_hint),
                                Modifier.padding(horizontal = WildlifeSpacing.Screen, vertical = 10.dp),
                                color = AlbumTheme.colors.inkSoft,
                            )
                        }
                    } else {
                        results(results, query, album.regionKey, actions)
                    }
                }
            }
        }
    }

@Composable
private fun searchIn(regionKey: String): String = stringResource(
    when (regionKey) {
        AlbumRegions.MEDITERRANEAN -> R.string.search_in_mediterranean_europe
        AlbumRegions.EAST_AFRICA -> R.string.search_in_east_africa
        AlbumRegions.CARIBBEAN -> R.string.search_in_caribbean
        else -> R.string.search
    },
)

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit, hint: String, modifier: Modifier) {
    val colors = AlbumTheme.colors
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    // Only when it opens, and not when the user comes back from a species.
    var opened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!opened) focus.requestFocus()
        opened = true
    }
    BasicTextField(
        query,
        onQuery,
        modifier
            .focusRequester(focus)
            .onFocusChanged { focused = it.isFocused }
            .semantics { contentDescription = hint },
        textStyle = AlbumTheme.type.lead.copy(color = colors.ink),
        singleLine = true,
        cursorBrush = SolidColor(colors.number),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Search,
        ),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        decorationBox = { field ->
            Row(
                Modifier
                    .heightIn(min = AlbumDimens.ButtonHeight)
                    .background(colors.surface, AlbumShapes.Control)
                    .then(if (focused) Modifier.border(AlbumDimens.Outline, colors.ink, AlbumShapes.Control) else Modifier)
                    .padding(start = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text(hint, style = AlbumTheme.type.lead, color = colors.inkSoft, maxLines = 1)
                    field()
                }
                if (query.isNotEmpty()) {
                    IconCircle(AlbumIcons.Close, stringResource(R.string.search_clear), {
                        onQuery("")
                        focus.requestFocus()
                    })
                }
            }
        },
    )
}

private fun LazyListScope.results(results: SearchResults, query: String, regionKey: String, actions: CollectionActions) {
    items(results.series, key = { it.series.key }) { progress ->
        SeriesResult(progress) { actions.onOpenAlbum(regionKey, progress.series.key) }
    }
    if (results.noneHere) {
        item("none") {
            val none = stringResource(R.string.search_none, query.trim())
            val less = stringResource(R.string.search_try_less)
            Text(
                if (results.otherRegions.isEmpty()) "$none $less" else none,
                Modifier.padding(horizontal = WildlifeSpacing.Screen, vertical = 14.dp),
                style = AlbumTheme.type.lead,
            )
        }
    }
    hits("found", R.string.found, results.found, actions)
    hits("to-find", R.string.filter_to_find, results.toFind, actions)
    hits("other", R.string.search_other_regions, results.otherRegions, actions, showRegion = true)
}

private fun LazyListScope.hits(
    key: String,
    title: Int,
    hits: List<SearchHit>,
    actions: CollectionActions,
    showRegion: Boolean = false,
) {
    if (hits.isEmpty()) return
    item(key) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = WildlifeSpacing.Screen, top = 18.dp, end = WildlifeSpacing.Screen, bottom = 4.dp)
                .semantics(mergeDescendants = true) { heading() },
        ) {
            Text(stringResource(title), Modifier.weight(1f), style = AlbumTheme.type.series)
            if (!showRegion) Text(hits.size.toString(), style = AlbumTheme.type.cardNameTwo)
        }
    }
    items(hits, key = { "$key-${it.entry.taxonId}" }) { hit ->
        val entry = hit.entry
        SpeciesRow(
            entry.card,
            if (showRegion) buildAnnotatedString { append(regionName(hit.regionKey)) } else hit.secondLine(),
            { actions.onSpecies(entry, hit.regionKey.takeUnless { entry.card.number == null }) },
            match = hit.letters.takeIf { hit.otherName == null },
        )
    }
}

/** The scientific name, after the other name if that is the one that was found. */
private fun SearchHit.secondLine() = buildAnnotatedString {
    val italic = SpanStyle(fontStyle = FontStyle.Italic)
    if (otherName == entry.scientificName) {
        withStyle(italic) { append(otherName.underlined(letters)) }
    } else {
        if (otherName != null) {
            append(otherName.underlined(letters))
            append(", ")
        }
        withStyle(italic) { append(entry.scientificName) }
    }
}

@Composable
private fun SeriesResult(progress: SeriesProgress, onClick: () -> Unit) = Column(
    Modifier
        .fillMaxWidth()
        .clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = WildlifeSpacing.Screen),
) {
    val soft = AlbumTheme.colors.inkSoft
    Row(
        Modifier.heightIn(min = AlbumDimens.ButtonHeight),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(AlbumIcons.Index, null, Modifier.size(20.dp))
        Text(progress.series.name.text(), Modifier.weight(1f), style = AlbumTheme.type.label)
        Text(stringResource(R.string.count_of, progress.found, progress.total), style = AlbumTheme.type.small, color = soft)
        Icon(AlbumIcons.Next, null, Modifier.size(20.dp), tint = soft)
    }
    HorizontalDivider(color = AlbumTheme.colors.line)
}
