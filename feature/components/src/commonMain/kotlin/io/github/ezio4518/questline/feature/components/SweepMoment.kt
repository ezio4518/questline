package io.github.ezio4518.questline.feature.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing
import kotlin.math.sin
import kotlin.random.Random

private const val SWEEP_MS = 2_200
private const val FADE_PART = 0.12f
private const val POP_PART = 0.18f
private const val TOO_FAR = 1.7f
private const val RAIN = 90
private const val SHADE = 0.92f

/** In heights of the screen. */
private const val RAIN_SPEED = 2.6f
private const val SWAYS = 8
private val SWAY = 14.dp

/** The day is won. It goes by itself, and a tap skips it. The card in the list stays. */
@Composable
internal fun SweepMoment(onEnd: () -> Unit) {
    var progress by remember { mutableFloatStateOf(0f) }
    val currentOnEnd by rememberUpdatedState(onEnd)
    LaunchedEffect(Unit) {
        animate(0f, 1f, animationSpec = tween(SWEEP_MS, easing = LinearEasing)) { value, _ ->
            progress = value
        }
        currentOnEnd()
    }
    SweepFrame(
        progress = { progress },
        modifier = Modifier.pointerInput(Unit) { detectTapGestures { currentOnEnd() } }
    )
}

/** @param progress from 0 to 1. It is read only while drawing. */
@Composable
internal fun SweepFrame(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    random: Random = Random.Default
) {
    val colors = MaterialTheme.colorScheme
    val signals = QuestlineTheme.signals
    val words = QuestlineTheme.words
    val rain = remember { List(RAIN) { Piece(it, random) } }
    val confetti = confettiColors()
    Box(
        modifier = modifier
            .fillMaxSize()
            // TalkBack hears it from the message and from the card in the list.
            .clearAndSetSemantics {}
            .graphicsLayer { alpha = fade(progress()) }
            .background(colors.background.copy(alpha = SHADE))
            .drawBehind {
                val time = progress()
                for (piece in rain) {
                    val sway = sin(piece.angle + time * 8) * 14.dp.toPx()
                    val y =
                        size.height *
                            ((time * 1.5f + 0.3f) * (0.5f + piece.reach) - piece.angle / 8)
                    val spot = Offset(piece.across * size.width + sway, y)
                    drawPiece(piece, spot, piece.spin * 2 * time, confetti, alpha = 1f)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .graphicsLayer {
                    val scale = pop(progress())
                    scaleX = scale
                    scaleY = scale
                }
                .padding(Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = QuestlineIcons.Check,
                contentDescription = null,
                modifier = Modifier
                    .size(88.dp)
                    .background(signals.done, CircleShape)
                    .padding(Spacing.l),
                tint = signals.onDone
            )
            Text(
                text = words.cleanSweep,
                color = colors.onBackground,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.displaySmall
            )
            Text(
                text = words.cleanSweepDetail,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

private fun fade(time: Float): Float = (minOf(time, 1 - time) / FADE_PART).coerceIn(0f, 1f)

/** Grows a little too far and comes back. */
private fun pop(time: Float): Float {
    val part = (time / POP_PART).coerceAtMost(1f) - 1
    return 1 + (TOO_FAR + 1) * part * part * part + TOO_FAR * part * part
}
