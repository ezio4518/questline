package io.github.ezio4518.questline.feature.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.core.model.IntroStep
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.words.onboarding
import io.github.ezio4518.questline.feature.components.TaskRow
import io.github.ezio4518.questline.feature.components.TaskRowState
import io.github.ezio4518.questline.feature.components.TriageChoice
import io.github.ezio4518.questline.feature.components.TriageRow
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing
import io.github.ezio4518.questline.feature.components.theme.mainRow

private const val PUSHES = 3

internal val IntroStep.hasPicture: Boolean get() = this <= IntroStep.PUSHES

/** The app itself in small. It takes no touch, and TalkBack reads the text below it. */
@Composable
internal fun StepPicture(step: IntroStep) = when (step) {
    IntroStep.WELCOME -> Mark()
    IntroStep.TIERS -> Picture { TierRows() }
    IntroStep.PANEL -> Picture { PhoneWithPanel() }
    IntroStep.PUSHES -> Picture { PushedTask() }
    IntroStep.RHYTHM, IntroStep.PHONE, IntroStep.FIRST_TASK -> Unit
}

@Composable
private fun Picture(content: @Composable () -> Unit) = Box(Modifier.clearAndSetSemantics {}) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Box(
            modifier = Modifier.heightIn(min = 232.dp).padding(Spacing.l),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
    Box(Modifier.matchParentSize().pointerInput(Unit) {})
}

@Composable
private fun TierRows() {
    val words = QuestlineTheme.words
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        for ((tier, title) in words.onboarding.examples) {
            val color = with(MaterialTheme.colorScheme) {
                if (tier == Tier.MAIN) primary else onSurfaceVariant
            }
            Text(words.tier(tier), color = color, style = MaterialTheme.typography.labelLarge)
            TaskRow(TaskRowState(TaskId(title), title, tier), onAction = {})
        }
    }
}

@Composable
private fun PushedTask() {
    val words = QuestlineTheme.words
    val (tier, title) = words.onboarding.examples.first()
    TriageRow(
        task = TaskRowState(TaskId(title), title, tier, pushCount = PUSHES),
        choices = listOf(words.doItToday, words.pickDate, words.letGo).map { TriageChoice(it) {} },
        onOpen = {}
    )
}

@Composable
private fun PhoneWithPanel() {
    val colors = MaterialTheme.colorScheme
    val frame = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .size(width = 128.dp, height = 200.dp)
            .clip(frame)
            .background(colors.background)
            .border(2.dp, colors.outlineVariant, frame)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(88.dp)
                .fillMaxHeight()
                .padding(vertical = Spacing.l)
                .background(
                    colors.surfaceContainerHigh,
                    RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)
                )
                .padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.s)
        ) {
            Line(colors.mainRow)
            Line(colors.mainRow)
            Line(colors.surfaceContainerHighest)
            Line(colors.surfaceContainerHighest)
        }
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 92.dp)
                .size(width = 4.dp, height = 52.dp)
                .background(colors.primary, CircleShape)
        )
    }
}

@Composable
private fun Line(color: Color) =
    Box(Modifier.fillMaxWidth().height(20.dp).background(color, MaterialTheme.shapes.extraSmall))

// The app icon, in degrees and in parts of its size.
private const val RING_START = 80f
private const val RING_TURN = 290f
private const val RING_EDGE = 0.09f
private const val RING_SIZE = 0.76f
private const val TAIL_START = 0.66f
private const val TAIL_END = 0.87f
private const val LINE_WIDTH = 0.16f

/** A day that fills up, and the handle of the panel as the tail of a Q. */
@Composable
private fun Mark() {
    val ring = MaterialTheme.colorScheme.onBackground
    val tail = MaterialTheme.colorScheme.primary
    Canvas(Modifier.padding(top = Spacing.xl).size(120.dp).clearAndSetSemantics {}) {
        val width = LINE_WIDTH * size.width
        val corner = Offset(size.width, size.height)
        drawArc(
            color = ring,
            startAngle = RING_START,
            sweepAngle = RING_TURN,
            useCenter = false,
            topLeft = corner * RING_EDGE,
            size = size * RING_SIZE,
            style = Stroke(width, cap = StrokeCap.Round)
        )
        drawLine(
            color = tail,
            start = corner * TAIL_START,
            end = corner * TAIL_END,
            strokeWidth = width,
            cap = StrokeCap.Round
        )
    }
}
