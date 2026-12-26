package io.github.ezio4518.questline.feature.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val BURST_MS = 1_000
private const val MANY = 44
private const val SOME = 28
private const val FEW = 14
private const val TURNS = 270f
private const val NEAREST = 0.35f
private const val OUTWARD = 0.25f
private val FAR = 190.dp
private val FALL = 90.dp
private val RING = 34.dp

/** One flight of confetti out of a checkbox. Not a data class: two at one place are two. */
internal class Burst(val origin: Offset, outcome: Outcome, random: Random = Random.Default) {
    val pieces: List<Piece> = List(outcome.pieces) { Piece(it, random) }
}

private val Outcome.pieces: Int
    get() = when (this) {
        Outcome.EARLY -> MANY
        Outcome.ON_TIME -> SOME
        Outcome.LATE -> FEW
    }

/**
 * @property reach how far it flies, as a part of the longest way.
 * @property across where it falls, as a part of the width.
 * @property wait how long it takes to come into sight.
 */
internal class Piece(val index: Int, random: Random) {
    val angle = random.nextFloat() * 2 * PI.toFloat()
    val reach = NEAREST + (1 - NEAREST) * random.nextFloat()
    val spin = (2 * random.nextFloat() - 1) * TURNS
    val across = random.nextFloat()
    val wait = random.nextFloat() / 2
}

/** @param place where this layer is in the window, because [Burst.origin] counts from there. */
@Composable
internal fun Confetti(burst: Burst, place: Offset, onEnd: () -> Unit) {
    var progress by remember { mutableFloatStateOf(0f) }
    val currentOnEnd by rememberUpdatedState(onEnd)
    LaunchedEffect(burst) {
        animate(0f, 1f, animationSpec = tween(BURST_MS, easing = LinearEasing)) { value, _ ->
            progress = value
        }
        currentOnEnd()
    }
    ConfettiFrame(burst, place, progress = { progress })
}

/** @param progress from 0 to 1. It is read only while drawing. */
@Composable
internal fun ConfettiFrame(burst: Burst, place: Offset, progress: () -> Float) {
    val colors = confettiColors()
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            val time = progress()
            val out = 1 - (1 - time) * (1 - time) * (1 - time)
            val center = burst.origin - place
            val fade = ((1 - time) * 2).coerceAtMost(1f)
            drawCircle(
                color = colors.first(),
                radius = RING.toPx() * out,
                center = center,
                alpha = (1 - out).coerceIn(0f, 1f),
                style = Stroke(3.dp.toPx())
            )
            for (piece in burst.pieces) {
                val way = FAR.toPx() * piece.reach * out
                // A checkbox is close to the edge, and what flies out there is not seen.
                val aside = cos(piece.angle) * way
                val isInward = (aside > 0) == (center.x < size.width / 2)
                val spot = center + Offset(
                    x = if (isInward) aside else aside * OUTWARD,
                    y = sin(piece.angle) * way + FALL.toPx() * time * time
                )
                drawPiece(piece, spot, piece.spin * time, colors, fade)
            }
        }
    )
}

@Composable
internal fun confettiColors(): List<Color> {
    val signals = QuestlineTheme.signals
    return listOf(signals.done, MaterialTheme.colorScheme.primary, signals.push)
}

internal fun DrawScope.drawPiece(
    piece: Piece,
    spot: Offset,
    turn: Float,
    colors: List<Color>,
    alpha: Float
) {
    val size = Size(5.dp.toPx(), 9.dp.toPx())
    rotate(turn, spot) {
        val corner = spot - Offset(size.width / 2, size.height / 2)
        drawRect(colors[piece.index % colors.size], corner, size, alpha)
    }
}
