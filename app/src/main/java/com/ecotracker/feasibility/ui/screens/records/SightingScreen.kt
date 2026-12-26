package com.wildlife.feasibility.ui.screens.records

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.data.hasExactPlace
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.AreaMap
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.SpeciesSilhouette
import com.wildlife.feasibility.ui.album.TextLink
import com.wildlife.feasibility.ui.album.UserPhoto
import com.wildlife.feasibility.ui.album.WildlifeMessage
import com.wildlife.feasibility.ui.screens.collection.AlbumBackground
import com.wildlife.feasibility.ui.screens.collection.BackOverPicture
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.fullText
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.screens.collection.partText
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.AlwaysDark
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** One sighting, dark in both themes: `docs/style.md` §10.3. */
@Composable
fun SightingScreen(uuid: String, state: RecordsUiState, actions: RecordsActions) = AlbumTheme {
    AlwaysDark {
        AlbumBackground {
            val records = state.records
            val sighting = records?.sighting(uuid)
            if (sighting != null) Page(sighting, records, actions)
            else if (!state.loading) Gone(stringResource(R.string.sighting_gone_title))
            BackOverPicture(actions.onBack)
        }
    }
}

/** A page whose sighting changed on iNaturalist while it was open. */
@Composable
internal fun Gone(title: String) = WildlifeMessage(
    title, stringResource(R.string.gone_text), Modifier.statusBarsPadding().padding(top = AlbumDimens.Target),
)

@Composable
private fun Page(sighting: Sighting, records: Records, actions: RecordsActions) {
    val same = records.sameSpecies(sighting)
    val outing = records.outing(sighting.uuid)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
        item("photos") { Photos(sighting) }
        item("title") { Title(sighting, actions) }
        item("location") { Location(sighting, records, actions) }
        item("links") {
            Column(Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Small)) {
                records.place(sighting.uuid)?.let { place ->
                    Line(stringResource(R.string.sighting_place), place.title()) { actions.onPlace(sighting.uuid) }
                }
                outing?.let { Line(stringResource(R.string.sighting_outing), it.title()) { actions.onOuting(it.id) } }
            }
        }
        if (same.size > 1) item("same") { SameSpecies(sighting, same, actions.onOtherSighting) }
        item("inaturalist") {
            TextLink(
                stringResource(R.string.sighting_open_inaturalist), { actions.onOpenObservation(sighting.uuid) },
                Modifier.padding(start = WildlifeSpacing.Small, top = WildlifeSpacing.Section),
            )
        }
    }
}

@Composable
private fun Photos(sighting: Sighting) {
    val urls = sighting.observation.photoUrls
    val colors = AlbumTheme.colors
    if (urls.isEmpty()) {
        Column(Modifier.fillMaxWidth().background(colors.slot).statusBarsPadding().padding(WildlifeSpacing.Screen)) {
            Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                SpeciesSilhouette(sighting.card?.silhouette, sighting.group, Modifier.size(150.dp), colors.silhouette)
            }
            Text(stringResource(R.string.sighting_no_photo), style = AlbumTheme.type.small, color = colors.inkSoft)
        }
        return
    }
    val phone = LocalConfiguration.current
    val highest = if (phone.orientation == Configuration.ORIENTATION_LANDSCAPE) phone.screenHeightDp * 0.8f
    else if (phone.smallestScreenWidthDp < 400) 450f else 600f
    val height = (phone.screenWidthDp / (sighting.observation.photoRatio ?: 1.33f))
        .coerceIn(minOf(300f, highest), highest).dp
    val pager = rememberPagerState { urls.size }
    Box(Modifier.fillMaxWidth().background(colors.slot)) {
        HorizontalPager(pager, Modifier.fillMaxWidth().height(height)) { page ->
            UserPhoto(
                urls[page], sighting.group, Modifier.fillMaxSize(), large = true,
                description = if (urls.size == 1) sighting.title()
                else stringResource(R.string.sighting_photo, page + 1, urls.size),
                // The whole photo, also when it has other proportions than the first.
                contentScale = ContentScale.Fit,
            )
        }
        if (urls.size > 1) {
            PageDots(
                urls.size, pager.currentPage,
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(WildlifeSpacing.Small)
                    .background(colors.page.copy(alpha = 0.7f), AlbumShapes.Control)
                    .padding(WildlifeSpacing.Small),
            )
        }
    }
}

@Composable
private fun Title(sighting: Sighting, actions: RecordsActions) {
    val observation = sighting.observation
    val colors = AlbumTheme.colors
    val card = sighting.card
    Column(Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Screen)) {
        if (observation.captive) Tag(stringResource(R.string.sighting_captive), filled = false)
        else if (sighting.first) Tag(stringResource(R.string.sighting_first), filled = true)
        Row(
            Modifier
                .padding(top = WildlifeSpacing.Micro)
                .heightIn(min = AlbumDimens.Target)
                .then(
                    if (card == null) Modifier else Modifier.clickable(
                        onClickLabel = stringResource(R.string.sighting_open_species), role = Role.Button,
                    ) { actions.onSpecies(card.taxonId, card.name, sighting.regionKey) },
                ),
            horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                sighting.title(),
                Modifier.weight(1f, fill = false).semantics { heading() },
                style = AlbumTheme.type.pageTitle.copy(
                    fontStyle = if (sighting.nameIsScientific && sighting.name != null) FontStyle.Italic else FontStyle.Normal,
                ),
            )
            if (card != null) Icon(AlbumIcons.Next, null, Modifier.size(24.dp))
        }
        val day = sighting.day?.fullText(appLocale()) ?: stringResource(R.string.species_no_date)
        Text(
            observation.observedTime?.let { stringResource(R.string.sighting_time, day, it) } ?: day,
            Modifier.padding(top = WildlifeSpacing.Micro),
            style = AlbumTheme.type.lead,
        )
        observation.note?.let {
            Text(it, Modifier.padding(top = WildlifeSpacing.Screen), style = AlbumTheme.type.lead)
        }
        Row(
            Modifier.padding(top = WildlifeSpacing.Card),
            horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                when {
                    observation.captive -> AlbumIcons.Minus
                    observation.speciesId != null && sighting.confirmed -> AlbumIcons.Check
                    else -> AlbumIcons.Clock
                },
                null, Modifier.size(20.dp), tint = colors.inkSoft,
            )
            Text(
                stringResource(
                    when {
                        observation.captive -> R.string.sighting_captive_text
                        observation.speciesId == null -> R.string.species_not_identified
                        sighting.confirmed -> R.string.sighting_confirmed
                        observation.qualityGrade == "casual" -> R.string.sighting_casual
                        else -> R.string.sighting_waiting
                    },
                ),
                style = AlbumTheme.type.small,
                color = colors.inkSoft,
            )
        }
    }
}

@Composable
private fun Tag(text: String, filled: Boolean) {
    val colors = AlbumTheme.colors
    Text(
        text,
        Modifier
            .then(
                if (filled) Modifier.background(colors.button, AlbumShapes.Card)
                else Modifier.border(AlbumDimens.Dash, colors.inkSoft, AlbumShapes.Card),
            )
            .padding(horizontal = WildlifeSpacing.Card, vertical = WildlifeSpacing.Small),
        style = AlbumTheme.type.cardName,
        color = if (filled) colors.onButton else colors.ink,
    )
}

/** What is known of the place: `docs/style.md` §10.17. */
@Composable
private fun Location(sighting: Sighting, records: Records, actions: RecordsActions) {
    val areas = records.areas(listOf(sighting))
    val hidden = sighting.uuid in records.hiddenFromMap
    if (!hidden && areas.isNotEmpty()) {
        val wide = !sighting.observation.hasExactPlace
        AreaMap(
            areas, stringResource(R.string.sighting_map_description),
            stringResource(if (wide) R.string.sighting_map_wide else R.string.sighting_map_note),
            Modifier.padding(top = WildlifeSpacing.Section), wide,
        )
        TextLink(
            stringResource(R.string.sighting_hide), { actions.onHiddenFromMap(sighting.uuid, true) },
            Modifier.padding(start = WildlifeSpacing.Small),
        )
        return
    }
    Row(
        Modifier
            .padding(horizontal = WildlifeSpacing.Screen)
            .padding(top = WildlifeSpacing.Section)
            .fillMaxWidth()
            .background(AlbumTheme.colors.surface, AlbumShapes.Panel)
            .padding(WildlifeSpacing.Screen),
        horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card),
    ) {
        Icon(AlbumIcons.Map, null, Modifier.size(24.dp), tint = AlbumTheme.colors.inkSoft)
        Column {
            Text(
                stringResource(if (hidden) R.string.sighting_hidden_title else R.string.sighting_private_title),
                style = AlbumTheme.type.label,
            )
            Text(
                stringResource(
                    when {
                        hidden -> R.string.sighting_hidden
                        sighting.regionText == null -> R.string.sighting_private_no_region
                        else -> R.string.sighting_private
                    },
                ),
                Modifier.padding(top = WildlifeSpacing.Micro),
                style = AlbumTheme.type.small,
                color = AlbumTheme.colors.inkSoft,
            )
            if (hidden) {
                TextLink(
                    stringResource(R.string.sighting_show), { actions.onHiddenFromMap(sighting.uuid, false) },
                    // The space inside the link lines it up with the text.
                    Modifier.offset(x = -WildlifeSpacing.Small),
                )
            }
        }
    }
}

@Composable
private fun Line(label: String, value: String, onClick: (() -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick))
            .heightIn(min = AlbumDimens.Target)
            .padding(vertical = WildlifeSpacing.Card),
        horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = AlbumTheme.type.body, color = AlbumTheme.colors.inkSoft)
        Text(value, Modifier.weight(1f), style = AlbumTheme.type.label)
        if (onClick != null) Icon(AlbumIcons.Next, null, Modifier.size(19.dp), tint = AlbumTheme.colors.inkSoft)
    }
    HorizontalDivider(color = AlbumTheme.colors.line)
}

@Composable
private fun SameSpecies(open: Sighting, all: List<Sighting>, onSighting: (String) -> Unit) {
    val index = all.indexOf(open)
    val locale = appLocale()
    SectionHeader(stringResource(R.string.sighting_of, index + 1, all.size))
    LazyRow(
        state = rememberLazyListState(index),
        contentPadding = PaddingValues(horizontal = WildlifeSpacing.Screen),
        horizontalArrangement = Arrangement.spacedBy(AlbumDimens.GridTwoColumnGap),
    ) {
        items(all, key = Sighting::uuid) { sighting ->
            val date = sighting.day?.partText("MMMy", locale) ?: stringResource(R.string.species_no_date)
            Column(
                Modifier.width(92.dp).clickable(
                    enabled = sighting != open, onClickLabel = stringResource(R.string.species_open_sighting),
                    role = Role.Button,
                ) { onSighting(sighting.uuid) }.semantics { contentDescription = date },
            ) {
                UserPhoto(
                    sighting.photoUrl, sighting.group,
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .then(
                            if (sighting != open) Modifier
                            else Modifier.border(AlbumDimens.Outline, AlbumTheme.colors.ink, AlbumShapes.Card),
                        )
                        .padding(if (sighting == open) AlbumDimens.Outline * 2 else 0.dp)
                        .clip(AlbumShapes.CardPhoto),
                )
                Text(
                    date, Modifier.padding(top = WildlifeSpacing.Micro),
                    style = AlbumTheme.type.credit, color = AlbumTheme.colors.inkSoft,
                )
            }
        }
    }
}
