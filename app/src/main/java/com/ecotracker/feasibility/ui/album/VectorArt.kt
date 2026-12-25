package com.wildlife.feasibility.ui.album

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser

/** Parses SVG path data, optionally moved and scaled into place. */
internal fun artPath(data: String, x: Float = 0f, y: Float = 0f, scaleX: Float = 1f, scaleY: Float = scaleX): Path {
    val path = PathParser().parsePathString(data).toPath()
    if (x != 0f || y != 0f || scaleX != 1f || scaleY != 1f) {
        path.transform(
            Matrix().apply {
                translate(x, y)
                scale(scaleX, scaleY)
            },
        )
    }
    return path
}

/** Draws in the units of the artwork: a square of [units] that fills the shortest side. */
internal fun DrawScope.inArtUnits(units: Float, draw: DrawScope.() -> Unit) {
    val scale = size.minDimension / units
    withTransform({
        translate((size.width - units * scale) / 2, (size.height - units * scale) / 2)
        scale(scale, scale, pivot = Offset.Zero)
    }, draw)
}
