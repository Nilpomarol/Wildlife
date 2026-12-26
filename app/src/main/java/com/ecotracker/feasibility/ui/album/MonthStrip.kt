package com.wildlife.feasibility.ui.album

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/**
 * Twelve small bars, from January. In two rows with large text, so that the letters fit.
 *
 * @param counts one number for each month.
 * @param description what a screen reader says before the months that have something.
 */
@Composable
fun MonthStrip(counts: List<Int>, description: String, locale: Locale, modifier: Modifier = Modifier) {
    val colors = AlbumTheme.colors
    val most = counts.max().coerceAtLeast(1)
    val months = Month.entries.filter { counts[it.ordinal] > 0 }
        .joinToString { it.getDisplayName(TextStyle.FULL_STANDALONE, locale) }
    Column(
        modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = "$description: $months" },
        verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
    ) {
        Month.entries.chunked(if (LocalDensity.current.fontScale >= LARGE_TEXT) 6 else 12).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
                row.forEach { month ->
                    val count = counts[month.ordinal]
                    Column(
                        Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(if (count == 0) 3.dp else (8 + 24 * count / most).dp)
                                .background(if (count == 0) colors.line else colors.accent, RoundedCornerShape(2.dp)),
                        )
                        Text(
                            month.getDisplayName(TextStyle.NARROW_STANDALONE, locale),
                            style = AlbumTheme.type.credit,
                            color = if (count == 0) colors.inkSoft else colors.ink,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}
