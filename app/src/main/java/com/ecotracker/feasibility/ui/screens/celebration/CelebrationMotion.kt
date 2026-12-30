package com.wildlife.feasibility.ui.screens.celebration

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumMotion
import com.wildlife.feasibility.ui.theme.MotionStep
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * When each part of a page begins: `docs/style.md` §11. One thing at a time, each in its own way.
 *
 * @param cards how many arrive one after another.
 * @param photoMs the photo or the ring that fills up.
 * @param stamp the second moment, after a silence: an Icon, an Essential, an award or a new rank.
 * @param leaves of a rare species, which fall one by one after the stamp, or after the silence when there is none.
 * @param reasons of the XP.
 * @param panels what changed, one after another.
 */
internal class CelebrationScore(
    cards: Int = 0, photoMs: Int = 0, stamp: Boolean = false, leaves: Int = 0, reasons: Int = 0, panels: Int = 0,
) {
    private var at = AlbumMotion.PAGE_MS / 2
    private fun next(ms: Int, thenMs: Int = ms) = MotionStep(at, ms).also { at += thenMs }

    val title = next(AlbumMotion.POP_MS, AlbumMotion.POP_MS / 2)
    val cards = List(cards) { next(AlbumMotion.CARD_MS, if (it == cards - 1) AlbumMotion.CARD_MS else AlbumMotion.NEXT_CARD_MS) }
    val photo = if (photoMs > 0) next(photoMs) else null
    val burst = MotionStep(at, AlbumMotion.BURST_MS)
    val stamp = if (stamp) {
        at += AlbumMotion.HOLD_MS
        next(AlbumMotion.STAMP_MS, AlbumMotion.STAMP_MS + AlbumMotion.SHAKE_MS)
    } else null
    val shake = this.stamp?.let { MotionStep(it.endMs, AlbumMotion.SHAKE_MS) }
    val stampBurst = this.stamp?.let { MotionStep(it.endMs, AlbumMotion.BURST_MS) }
    val leaves = List(leaves) {
        if (it == 0 && !stamp) at += AlbumMotion.HOLD_MS
        next(AlbumMotion.LEAF_MS)
    }
    /** For what has no stamp. */
    val leavesBurst = this.leaves.lastOrNull()?.takeIf { !stamp }?.let { MotionStep(it.endMs, AlbumMotion.BURST_MS) }
    val total = next(AlbumMotion.POP_MS, AlbumMotion.POP_MS / 2)
    val reasons = List(reasons) { next(AlbumMotion.REASON_MS) }
    val panels = List(panels) { next(AlbumMotion.PANEL_MS, AlbumMotion.PANEL_MS * 2 / 3) }
    val button = next(AlbumMotion.POP_MS)
    val endMs = maxOf(button.endMs, burst.endMs, stampBurst?.endMs ?: 0, leavesBurst?.endMs ?: 0)

    /** How many leaves have arrived. */
    fun leavesAt(elapsedMs: Float): Float = leaves.fold(0f) { sum, leaf -> sum + leaf.at(elapsedMs) }

    /** The moments to feel in the hand, and how. */
    val beats: List<Pair<Int, Int>> = buildList {
        if (cards > 1) this@CelebrationScore.cards.forEach { add(it.endMs to HapticFeedbackConstants.CLOCK_TICK) }
        else photo?.let { add(it.endMs to HapticFeedbackConstants.CONTEXT_CLICK) }
        this@CelebrationScore.stamp?.let { add(it.endMs to STRONG) }
        this@CelebrationScore.leaves.forEach {
            add(it.endMs to if (it.endMs == leavesBurst?.startMs) STRONG else HapticFeedbackConstants.CLOCK_TICK)
        }
        this@CelebrationScore.reasons.forEach { add(it.startMs to HapticFeedbackConstants.CLOCK_TICK) }
    }.sortedBy { it.first }
}

private val STRONG = if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS

/** Goes a little too far and comes back. */
private val Overshoot = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

/** A title, a number or a button. */
internal fun Modifier.pops(step: MotionStep, elapsedMs: () -> Float) = graphicsLayer {
    val done = step.at(elapsedMs())
    alpha = (done * 2).coerceAtMost(1f)
    scaleX = 0.5f + 0.5f * Overshoot.transform(done)
    scaleY = scaleX
}

/** A card thrown on the page. Two in a row turn to opposite sides. */
internal fun Modifier.lands(step: MotionStep, elapsedMs: () -> Float, place: Int = 0) = graphicsLayer {
    val done = step.at(elapsedMs())
    val left = 1 - Overshoot.transform(done)
    alpha = (done * 3).coerceAtMost(1f)
    translationY = left * 160.dp.toPx()
    rotationZ = left * if (place % 2 == 0) -14f else 14f
}

/** A panel that comes from below. */
internal fun Modifier.rises(done: () -> Float) = graphicsLayer {
    val risen = LinearOutSlowInEasing.transform((done() * 1.6f).coerceAtMost(1f))
    alpha = risen
    translationY = (1 - risen) * 32.dp.toPx()
}

/** Falls from close to the eye and stays a little crooked. */
internal fun Modifier.stamps(step: MotionStep, elapsedMs: () -> Float) = graphicsLayer {
    val done = step.at(elapsedMs())
    alpha = (done * 2).coerceAtMost(1f)
    scaleX = 1 + 2.2f * (1 - FastOutLinearInEasing.transform(done))
    scaleY = scaleX
    rotationZ = AlbumDimens.STAMP_TILT
}

/** The size of something small that falls from close to the eye. Nothing before that. */
internal fun falling(done: Float): Float = if (done <= 0f) 0f else 1 + 6 * (1 - FastOutLinearInEasing.transform(done))

/** What is under a stamp when it falls. */
internal fun Modifier.shakes(step: MotionStep, elapsedMs: () -> Float) = graphicsLayer {
    val done = step.at(elapsedMs())
    rotationZ = sin(done * PI.toFloat() * 5) * (1 - done) * 2.5f
    translationX = sin(done * PI.toFloat() * 7) * (1 - done) * 6.dp.toPx()
}

/**
 * The emblem trembles while its ring fills up, shrinks to nothing with the [CelebrationScore.stamp], and the
 * new one comes out of it.
 */
internal fun Modifier.transforms(score: CelebrationScore, elapsedMs: () -> Float) = graphicsLayer {
    val now = elapsedMs()
    val filled = score.photo!!.at(now)
    val shrunk = score.stamp!!.at(now)
    val out = score.shake!!.at(now)
    rotationZ = if (shrunk < 1f) sin(now / 22) * filled * 4 else 0f
    scaleX = if (shrunk < 1f) (1 + 0.1f * filled) * (1 - 0.85f * FastOutLinearInEasing.transform(shrunk))
    else 0.15f + 0.85f * Overshoot.transform(out)
    scaleY = scaleX
}

internal fun eased(done: Float): Float = FastOutSlowInEasing.transform(done)

/** Pieces of paper out of one point. None is left at the end. */
internal fun DrawScope.confetti(from: Offset, done: Float, pieces: Int, colors: List<Color>) {
    if (done <= 0f || done >= 1f) return
    val out = 1 - (1 - done) * (1 - done) * (1 - done)
    val piece = Size(7.dp.toPx(), 12.dp.toPx())
    repeat(pieces) { i ->
        // Two steps with nothing in common, so that they make no pattern.
        val angle = 2 * PI.toFloat() * ((i * 0.7549f) % 1f)
        val reach = size.minDimension * (0.3f + 0.45f * ((i * 0.5698f) % 1f)) * out
        val at = from + Offset(cos(angle) * reach, sin(angle) * reach + size.height * 0.25f * done * done)
        rotate(i * 47f + done * if (i % 2 == 0) 540f else -540f, at) {
            drawRoundRect(
                colors[i % colors.size], at - Offset(piece.width / 2, piece.height / 2), piece, CornerRadius(2.dp.toPx()),
                alpha = (2 * (1 - done)).coerceAtMost(1f),
            )
        }
    }
}

/** Light from behind the most important things. They open, turn a little and stay. */
internal fun DrawScope.rays(from: Offset, done: Float, color: Color) {
    if (done <= 0f) return
    val far = size.maxDimension * eased(done)
    val half = PI.toFloat() / RAYS / 2
    repeat(RAYS) { i ->
        val middle = 2 * PI.toFloat() * i / RAYS + 0.5f * eased(done)
        val ray = Path().apply {
            moveTo(from.x, from.y)
            lineTo(from.x + cos(middle - half) * far, from.y + sin(middle - half) * far)
            lineTo(from.x + cos(middle + half) * far, from.y + sin(middle + half) * far)
            close()
        }
        drawPath(ray, color, alpha = 0.13f)
    }
}

private const val RAYS = 14
