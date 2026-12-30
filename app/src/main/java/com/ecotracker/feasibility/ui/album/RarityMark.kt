package com.wildlife.feasibility.ui.album

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumFixedColors
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** The levels that somebody has reviewed, from the easiest to find. */
internal val RARITY_LEVELS = EncounterRarity.entries - EncounterRarity.UNKNOWN

/** Null while nobody has reviewed it, and then nothing is said. */
internal val EncounterRarity.title: Int?
    get() = when (this) {
        EncounterRarity.UNKNOWN -> null
        EncounterRarity.COMMON -> R.string.rarity_common
        EncounterRarity.UNCOMMON -> R.string.rarity_uncommon
        EncounterRarity.RARE -> R.string.rarity_rare
        EncounterRarity.VERY_RARE -> R.string.rarity_very_rare
    }

/** How many leaves it has. The number says the same as the colour. */
internal val EncounterRarity.leaves: Int
    get() = when (this) {
        EncounterRarity.VERY_RARE -> MOST_LEAVES
        EncounterRarity.RARE -> 2
        EncounterRarity.UNCOMMON -> 1
        else -> 0
    }

private val EncounterRarity.color: Color
    get() = when (this) {
        EncounterRarity.VERY_RARE -> AlbumFixedColors.VeryRare
        EncounterRarity.RARE -> AlbumFixedColors.Rare
        else -> AlbumFixedColors.Uncommon
    }

/**
 * How rare a species is, as one to three leaves of the colour of its level. Always at the bottom right of what
 * it is about: the top right is for the stamp of an Icon or an Essential.
 *
 * @param shown how many of them have arrived, while they fall one by one.
 */
@Composable
internal fun RarityLeaves(
    rarity: EncounterRarity, modifier: Modifier = Modifier, size: Dp = AlbumDimens.Leaf, shown: () -> Float = ALL_LEAVES,
    color: Color = rarity.color, edge: Color = AlbumTheme.colors.card,
) {
    if (rarity.leaves == 0) return
    Canvas(modifier.size(leavesWidth(rarity.leaves, size), size)) {
        val arrived = shown()
        repeat(rarity.leaves) { i ->
            val done = (arrived - i).coerceIn(0f, 1f)
            if (done > 0f) translate(i * size.toPx() * LEAF_STEP) {
                scale(1 + 2 * (1 - done), Offset(size.toPx() / 2, size.toPx() / 2)) { leaf(color, edge, size.toPx()) }
            }
        }
    }
}

private fun leavesWidth(count: Int, size: Dp) = size * (1 + (count - 1) * LEAF_STEP)

/** A simple leaf with one line in the middle, with an edge that keeps it clear of any photo. */
private fun DrawScope.leaf(color: Color, edge: Color, side: Float) = scale(side / LEAF_UNITS, Offset.Zero) {
    fun line(width: Float) = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawPath(LeafStem, edge, style = line(6.5f))
    drawPath(LeafBlade, edge, style = line(4f))
    drawPath(LeafStem, color, style = line(2.8f))
    drawPath(LeafBlade, color)
    drawPath(LeafMiddle, edge, style = line(1.8f))
}

private val LeafBlade = artPath("M5.5 18.5C2.5 9 9 3 21 3C21 15 15 21.5 5.5 18.5z")
private val LeafStem = artPath("M3 21L6 18")
private val LeafMiddle = artPath("M6.5 17.5L14 10")
private const val LEAF_UNITS = 24f
/** From one leaf to the next, in leaves. */
private const val LEAF_STEP = 0.88f
private const val MOST_LEAVES = 3
internal val ALL_LEAVES = { MOST_LEAVES.toFloat() }

/** The leaves and the name of the level, in its colour, on the photo of a large card. A common species has only the name. */
@Composable
internal fun RarityPill(rarity: EncounterRarity, modifier: Modifier = Modifier, shown: () -> Float = ALL_LEAVES) {
    val colors = AlbumTheme.colors
    val name = stringResource(rarity.title ?: return)
    val spoken = stringResource(R.string.rarity_description, name)
    val coloured = rarity.leaves > 0
    val fill = if (coloured) rarity.color else colors.card
    val ink = if (coloured) AlbumFixedColors.OnStrong else colors.onCard
    Row(
        modifier.clearAndSetSemantics { contentDescription = spoken }.graphicsLayer { alpha = (shown() * 2).coerceAtMost(1f) }
            .background(fill, AlbumShapes.Card).border(AlbumDimens.Outline, if (coloured) colors.card else colors.onCard, AlbumShapes.Card)
            .padding(horizontal = WildlifeSpacing.Card, vertical = WildlifeSpacing.Micro),
        Arrangement.spacedBy(WildlifeSpacing.Micro), Alignment.CenterVertically,
    ) {
        RarityLeaves(rarity, shown = shown, color = ink, edge = fill)
        Text(name, style = AlbumTheme.type.label, color = ink, maxLines = 1)
    }
}

/** The part of a [WildlifeMenu] that filters by rarity. Several levels can be on, and none means all the species. */
@Composable
internal fun RarityChoices(chosen: Set<EncounterRarity>, onChosen: (Set<EncounterRarity>) -> Unit) {
    ChoiceTitle(stringResource(R.string.rarity), Modifier.padding(top = WildlifeSpacing.Small))
    RARITY_LEVELS.forEach { level ->
        val on = level in chosen
        ChoiceRow(stringResource(level.title!!), on, { onChosen(if (on) chosen - level else chosen + level) }, several = true) {
            Box(Modifier.width(leavesWidth(MOST_LEAVES, AlbumDimens.Leaf))) { RarityLeaves(level) }
        }
    }
}

/** Which levels are on and how many species that leaves, while the menu is closed. Nothing when all are shown. */
@Composable
internal fun RarityStrip(chosen: Set<EncounterRarity>, species: Int, onClear: () -> Unit, modifier: Modifier = Modifier) {
    if (chosen.isEmpty()) return
    val names = RARITY_LEVELS.filter { it in chosen }.map { stringResource(it.title!!) }.joinToString()
    Row(
        modifier.fillMaxWidth().heightIn(min = AlbumDimens.Target).background(AlbumTheme.colors.surface, AlbumShapes.Card)
            .padding(start = WildlifeSpacing.Card),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "$names · " + pluralStringResource(R.plurals.species_count, species, species),
            Modifier.weight(1f).padding(vertical = WildlifeSpacing.Small), style = AlbumTheme.type.small,
        )
        IconCircle(AlbumIcons.Close, stringResource(R.string.rarity_clear), onClear)
    }
}
