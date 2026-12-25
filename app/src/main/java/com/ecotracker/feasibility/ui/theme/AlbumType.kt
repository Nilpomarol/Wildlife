package com.wildlife.feasibility.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.wildlife.feasibility.R

/**
 * The two Àlbum families, under the SIL Open Font License: see `docs/licenses/SofiaSans.md`.
 * One static file per weight, because one variable file declared at several weights draws them all
 * the same.
 */
private val Display = FontFamily(
    Font(R.font.sofia_sans_extra_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.sofia_sans_extra_condensed_bold, FontWeight.Bold),
    Font(R.font.sofia_sans_extra_condensed_semibold_italic, FontWeight.SemiBold, FontStyle.Italic),
    Font(R.font.sofia_sans_extra_condensed_bold_italic, FontWeight.Bold, FontStyle.Italic),
)

private val Text = FontFamily(
    Font(R.font.sofia_sans_regular, FontWeight.Normal),
    Font(R.font.sofia_sans_semibold, FontWeight.SemiBold),
    Font(R.font.sofia_sans_bold, FontWeight.Bold),
    Font(R.font.sofia_sans_italic, FontWeight.Normal, FontStyle.Italic),
)

/** The styles of `docs/style.md` §5. */
@Immutable
data class AlbumTypography(
    val celebration: TextStyle,
    val pageTitleLarge: TextStyle,
    val pageTitle: TextStyle,
    val memoryTitle: TextStyle,
    val section: TextStyle,
    val series: TextStyle,
    val cardNameLarge: TextStyle,
    val cardNumberLarge: TextStyle,
    val cardNameTwo: TextStyle,
    val cardName: TextStyle,
    val cardNameFive: TextStyle,
    val button: TextStyle,
    val lead: TextStyle,
    val body: TextStyle,
    val label: TextStyle,
    val small: TextStyle,
    val credit: TextStyle,
)

private fun display(size: Int, lineHeight: Double) = TextStyle(
    fontFamily = Display,
    fontWeight = FontWeight.Bold,
    fontSize = size.sp,
    lineHeight = lineHeight.em,
    // Keeps the accents of a first line such as "Àguila" when lines are this close.
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    hyphens = Hyphens.Auto,
    lineBreak = LineBreak.Heading,
)

private fun text(size: Int, lineHeight: Double, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = Text,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.em,
)

/** @param compact for phones narrower than 400dp, where the largest titles are smaller. */
internal fun albumTypography(compact: Boolean) = AlbumTypography(
    celebration = display(if (compact) 46 else 62, 0.90),
    pageTitleLarge = display(if (compact) 44 else 50, 0.95),
    pageTitle = display(40, 0.98),
    memoryTitle = display(if (compact) 36 else 41, 0.97),
    section = display(27, 1.0),
    series = display(24, 1.02),
    cardNameLarge = display(if (compact) 26 else 29, 0.95),
    cardNumberLarge = display(if (compact) 36 else 42, 0.80),
    cardNameTwo = display(22, 1.02),
    cardName = display(18, 1.02),
    cardNameFive = display(if (compact) 13 else 14, 1.0),
    button = display(20, 1.0),
    lead = text(18, 1.36),
    body = text(16, 1.40),
    label = text(15, 1.20, FontWeight.SemiBold),
    small = text(14, 1.32),
    credit = text(13, 1.35),
)

/** The same styles for standard Material components, so that a dialog or a form matches. */
internal fun AlbumTypography.asMaterial() = Typography(
    displayLarge = pageTitleLarge,
    displayMedium = pageTitle,
    displaySmall = pageTitle,
    headlineLarge = pageTitle,
    headlineMedium = section,
    headlineSmall = series,
    titleLarge = section,
    titleMedium = label,
    titleSmall = label,
    bodyLarge = body,
    bodyMedium = body,
    bodySmall = small,
    labelLarge = label,
    labelMedium = small,
    labelSmall = credit,
)
