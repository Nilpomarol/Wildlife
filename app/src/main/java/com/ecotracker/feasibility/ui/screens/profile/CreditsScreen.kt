package com.wildlife.feasibility.ui.screens.profile

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.ListRow
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.screens.records.PlainPage
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** Where everything that the user did not make comes from. Each one opens its website. */
@Composable
fun CreditsScreen(onBack: () -> Unit, onUrl: (String) -> Unit) = PlainPage(stringResource(R.string.credits_title), onBack) {
    LazyColumn(contentPadding = pageEnd()) {
        item {
            Text(
                stringResource(R.string.credits_text),
                Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(bottom = WildlifeSpacing.Card), style = AlbumTheme.type.body,
            )
            for ((name, text, url) in SOURCES) ListRow(name, note = stringResource(text)) { onUrl(url) }
        }
    }
}

private val SOURCES = listOf(
    Triple("iNaturalist", R.string.credits_inaturalist, "https://www.inaturalist.org"),
    Triple("Wikipedia", R.string.credits_wikipedia, "https://www.wikipedia.org"),
    Triple("Wikimedia Commons", R.string.credits_commons, "https://commons.wikimedia.org"),
    Triple("PhyloPic", R.string.credits_phylopic, "https://www.phylopic.org"),
    Triple("OpenStreetMap", R.string.credits_osm, "https://www.openstreetmap.org/copyright"),
    Triple("OpenFreeMap", R.string.credits_openfreemap, "https://openfreemap.org"),
    Triple("Terrain Tiles", R.string.credits_terrain, "https://registry.opendata.aws/terrain-tiles/"),
    Triple("Natural Earth", R.string.credits_natural_earth, "https://www.naturalearthdata.com"),
    Triple("Sofia Sans", R.string.credits_sofia, "https://fonts.google.com/specimen/Sofia+Sans"),
)
