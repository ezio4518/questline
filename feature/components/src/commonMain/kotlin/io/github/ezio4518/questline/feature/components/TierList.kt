package io.github.ezio4518.questline.feature.components

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing

/**
 * A heading and its rows, as items of the LazyColumn around them. A column inside a column would
 * build every row, also those below the screen.
 *
 * The key ties a row to its task. Without it, a done task would redraw all the rows below it.
 */
fun LazyListScope.tierList(list: TierListState, onDoneChange: (TaskId, Boolean) -> Unit) {
    item(key = list.tier.name, contentType = "heading") {
        TierHeading(list.tier, list.tasks.size, moving())
    }
    if (list.tasks.isEmpty()) {
        item(key = "${list.tier.name} empty", contentType = "empty") {
            EmptyTier(list.tier, moving())
        }
    }
    taskRows(list.tasks, onDoneChange)
}

fun LazyListScope.taskRows(tasks: List<TaskRowState>, onDoneChange: (TaskId, Boolean) -> Unit) {
    items(tasks, key = { it.id.value }, contentType = { "task" }) { task ->
        TaskRow(
            task = task,
            onDoneChange = { done -> onDoneChange(task.id, done) },
            modifier = moving().padding(bottom = Spacing.s)
        )
    }
}

/** The open tasks of one tier, from top to bottom. */
@Immutable
data class TierListState(val tier: Tier, val tasks: List<TaskRowState>)

private const val MOVE_MS = 400

/** A finished row slides to its new place in 400 ms, unless the phone has animations off. */
private fun LazyItemScope.moving(): Modifier = Modifier.animateItem(
    fadeInSpec = tween(MOVE_MS),
    placementSpec = tween(MOVE_MS),
    fadeOutSpec = tween(MOVE_MS)
)

@Composable
private fun TierHeading(tier: Tier, count: Int, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val color = if (tier == Tier.MAIN) colors.primary else colors.onSurfaceVariant
    Row(
        modifier = modifier
            .padding(top = Spacing.xl, bottom = Spacing.s)
            .semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val dot = Modifier.size(7.dp)
        Box(
            if (tier == Tier.BONUS) {
                dot.border(1.dp, color, CircleShape)
            } else {
                dot.background(color, CircleShape)
            }
        )
        Text(
            text = QuestlineTheme.words.tier(tier),
            color = color,
            style = MaterialTheme.typography.titleSmall
        )
        Text(
            text = count.toString(),
            color = colors.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun EmptyTier(tier: Tier, modifier: Modifier = Modifier) {
    val words = QuestlineTheme.words
    Text(
        text = if (tier == Tier.MAIN) words.emptyMain else words.emptyTier,
        modifier = modifier.padding(vertical = Spacing.xs),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall
    )
}

@Preview
@Composable
private fun TierListPreview() {
    val tasks = listOf("Finish Q4 planning doc", "Gym, legs day").map {
        TaskRowState(TaskId(it), it, Tier.MAIN)
    }
    QuestlineTheme {
        LazyColumn { tierList(TierListState(Tier.MAIN, tasks), onDoneChange = { _, _ -> }) }
    }
}
