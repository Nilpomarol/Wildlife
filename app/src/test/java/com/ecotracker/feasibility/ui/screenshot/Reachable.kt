package com.wildlife.feasibility.ui.screenshot

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.text.TextLayoutResult
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals

/**
 * Takes the picture of a page and checks what it does not show: everything that can be tapped says
 * what it is to a screen reader and is at least 48dp, and no text is cut (`docs/style.md` §9 and §12).
 */
internal fun SemanticsNodeInteraction.capturePage(path: String) {
    captureRoboImage(path)
    val page = fetchSemanticsNode()
    assertEquals(path, emptyList<String>(), page.andInside().mapNotNull { it.problem(page) }.toList())
}

private fun SemanticsNode.andInside(): Sequence<SemanticsNode> = sequenceOf(this) + children.asSequence().flatMap { it.andInside() }

private fun SemanticsNode.problem(page: SemanticsNode): String? {
    val bounds = boundsInRoot
    // Outside the picture, or it goes on under its lower edge.
    if (bounds.isEmpty || bounds.bottom >= page.boundsInRoot.bottom) return null
    // A name inside a sentence. Screen readers get it from the sentence.
    if (config.any { it.key.name == "InvisibleToUser" }) return null

    val text = config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString { it.text }
    val label = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().joinToString() + text
    if (SemanticsActions.OnClick in config) {
        if (label.isBlank()) return "without a name: $bounds"
        val smallest = minOf(size.width, size.height) / layoutInfo.density.density
        if (smallest < TARGET_DP - 0.5f) return "$label: $smallest dp"
    }
    val layouts = mutableListOf<TextLayoutResult>()
    config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
    return "cut: $text".takeIf {
        // A long text may open with a link under it.
        layouts.any { it.layoutInput.maxLines < LONG_TEXT && ((0 until it.lineCount).any(it::isLineEllipsized) || it.multiParagraph.didExceedMaxLines) }
    }
}

private const val TARGET_DP = 48f
private const val LONG_TEXT = 4
