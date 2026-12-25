package io.github.ezio4518.questline.feature.panel

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.QuickAdd
import io.github.ezio4518.questline.core.words.PanelTexts
import io.github.ezio4518.questline.core.words.longText
import io.github.ezio4518.questline.feature.components.CleanSweepCard
import io.github.ezio4518.questline.feature.components.ProgressRing
import io.github.ezio4518.questline.feature.components.QuestlineIcons
import io.github.ezio4518.questline.feature.components.QuickAddBar
import io.github.ezio4518.questline.feature.components.QuickAddInput
import io.github.ezio4518.questline.feature.components.TaskAction
import io.github.ezio4518.questline.feature.components.rememberSectionDrag
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing
import io.github.ezio4518.questline.feature.components.tierList
import io.github.ezio4518.questline.feature.prompts.Prompt
import io.github.ezio4518.questline.feature.prompts.PromptAnswer
import io.github.ezio4518.questline.feature.today.TodayState
import kotlin.math.roundToInt

private const val PART_OF_THE_WINDOW = 0.85f
private val WIDEST = 360.dp
private const val SCRIM = 0.5f

/** Bonus Quest stays in the app. The panel is for what the day is about. */
private val TIERS = listOf(Tier.MAIN, Tier.SIDE)

/** The bars of the system lie above the panel. Its left edge is inside the screen. */
internal val panelInsets: WindowInsets
    @Composable
    get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)

/** The handle needs it to know how far a finger has to go. */
fun panelWidth(window: Dp): Dp = (window * PART_OF_THE_WINDOW).coerceAtMost(WIDEST)

/**
 * The day at the right edge, above any app.
 *
 * @param openness from 0 for closed to 1 for open. It is read only while drawing and placing, so
 * nothing is composed again while the panel moves.
 * @param today null until the first read is done.
 * @param draft what the user types for a new task, or null while nobody adds one.
 */
@Composable
fun PanelScreen(
    openness: () -> Float,
    today: TodayState?,
    prompt: Prompt?,
    draft: QuickAddInput?,
    onAnswer: (PromptAnswer) -> Unit,
    onDraftChange: (QuickAddInput?) -> Unit,
    onAdd: (QuickAdd) -> Unit,
    onAction: (TaskAction) -> Unit,
    onAppOpen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    messageBar: @Composable () -> Unit = {}
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val width = panelWidth(maxWidth)
        Scrim(openness, onClose)
        Surface(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset { IntOffset(((1 - openness()) * width.toPx()).roundToInt(), 0) }
                .width(width)
                .fillMaxHeight()
                .closedBySwipe(onClose),
            shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
            color = MaterialTheme.colorScheme.background
        ) {
            if (today != null) {
                Day(today, onAction, onAppOpen) {
                    messageBar()
                    QuickAddBar(
                        onClick = { onDraftChange(QuickAddInput()) },
                        modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.m)
                    )
                }
                if (draft != null) PanelQuickAdd(draft, today.date, onDraftChange, onAdd)
            }
            if (prompt != null) PanelPrompt(prompt, onAnswer)
        }
    }
}

@Composable
private fun Scrim(openness: () -> Float, onClose: () -> Unit) {
    val color = MaterialTheme.colorScheme.scrim
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(color, alpha = SCRIM * openness()) }
            .pointerInput(onClose) { detectTapGestures { onClose() } }
            .semantics {
                contentDescription = PanelTexts.CLOSE_PANEL
                onClick {
                    onClose()
                    true
                }
            }
    )
}

/** A row takes its own swipes. This is for everything around the rows. */
@Composable
private fun Modifier.closedBySwipe(onClose: () -> Unit): Modifier {
    val fast = 400.dp
    return draggable(
        state = rememberDraggableState {},
        orientation = Orientation.Horizontal,
        onDragStopped = { velocity -> if (velocity > fast.value) onClose() }
    )
}

@Composable
private fun Day(
    today: TodayState,
    onAction: (TaskAction) -> Unit,
    onAppOpen: () -> Unit,
    bottom: @Composable ColumnScope.() -> Unit
) {
    val listState = rememberLazyListState()
    val tiers = today.tiers.filter { it.key in TIERS }
    val drag = rememberSectionDrag(tiers, listState) { task, tier, below ->
        onAction(TaskAction.Move(task.id, tier, below?.id))
        true
    }
    Column(Modifier.windowInsetsPadding(panelInsets)) {
        Header(today, onAppOpen)
        LazyColumn(
            modifier = Modifier.weight(1f),
            state = listState,
            contentPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.s)
        ) {
            if (tiers.all { it.tasks.isEmpty() } && today.mainTotal == 0) {
                item(key = "empty") {
                    Text(
                        text = QuestlineTheme.words.emptyToday,
                        modifier = Modifier.padding(vertical = 40.dp),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            } else {
                for (tier in TIERS) {
                    if (tier == Tier.MAIN && today.isSwept) {
                        item(key = "swept") { CleanSweepCard(Modifier.padding(top = Spacing.l)) }
                    } else {
                        tierList(tier, drag, onAction)
                    }
                }
            }
        }
        bottom()
    }
}

@Composable
private fun Header(today: TodayState, onAppOpen: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Spacing.l, top = Spacing.m, end = Spacing.s),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = today.date.longText(),
            modifier = Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleMedium
        )
        if (today.mainTotal > 0) ProgressRing(today.mainDone, today.mainTotal)
        IconButton(onClick = onAppOpen) {
            Icon(QuestlineIcons.OpenApp, contentDescription = PanelTexts.OPEN_APP)
        }
    }
}
