package com.wildlife.feasibility.ui.album

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumMotion
import com.wildlife.feasibility.ui.theme.AlbumShapes

/**
 * A large card with two sides of the same size, so that turning it moves nothing else. With reduced
 * motion it changes sides without turning.
 *
 * @param raised true for something the user has.
 * @param over something on its corner, which the card would cut. It turns with it and is on both sides.
 * @param onClick what a tap does, if anything. The control that turns the card is next to it.
 */
@Composable
fun FlipCard(
    turned: Boolean,
    raised: Boolean,
    modifier: Modifier = Modifier,
    clickLabel: String? = null,
    onClick: (() -> Unit)? = null,
    over: @Composable BoxScope.() -> Unit = {},
    front: @Composable () -> Unit,
    back: @Composable () -> Unit,
) {
    val turn = animateFloatAsState(if (turned) 1f else 0f, tween(AlbumMotion.CARD_TURN_MS), label = "turn")
    val showsBack by remember { derivedStateOf { turn.value > 0.5f } }
    Box(
        modifier
            .height(IntrinsicSize.Max)
            .graphicsLayer {
                rotationY = turn.value * 180f
                cameraDistance = 16f * density
            },
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .then(if (raised) Modifier.shadow(AlbumDimens.CardElevation, AlbumShapes.Large) else Modifier)
                .then(
                    if (onClick == null) Modifier
                    else Modifier.clip(AlbumShapes.Large).clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick),
                ),
        ) {
            Side(visible = !showsBack) { front() }
            Side(Modifier.graphicsLayer { rotationY = 180f }, visible = showsBack) { back() }
        }
        Box(Modifier.matchParentSize().graphicsLayer { rotationY = if (showsBack) 180f else 0f }, content = over)
    }
}

/** Both sides are always there, so that the card is as high as the highest. */
@Composable
private fun Side(modifier: Modifier = Modifier, visible: Boolean, content: @Composable () -> Unit) = Box(
    modifier
        .fillMaxHeight()
        .graphicsLayer { alpha = if (visible) 1f else 0f }
        .then(if (visible) Modifier else Modifier.clearAndSetSemantics {}),
    propagateMinConstraints = true,
) { content() }
