package io.github.ezio4518.questline.feature.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing

/** A task that waits for a decision, with the [choices] in plain sight. A tap on it opens it. */
@Composable
fun TriageRow(
    task: TaskRowState,
    choices: List<TriageChoice>,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(Modifier.padding(horizontal = Spacing.l, vertical = Spacing.m)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onOpen),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                Text(
                    text = task.title,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 2,
                    style = MaterialTheme.typography.bodyLarge
                )
                TaskBadges(task)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                for (choice in choices) {
                    AssistChip(onClick = choice.onClick, label = { Text(choice.label) })
                }
            }
        }
    }
}

@Preview
@Composable
private fun TriageRowPreview() {
    QuestlineTheme {
        TriageRow(
            task = TaskRowState(TaskId("a"), "Submit visa form", Tier.MAIN, pushCount = 1),
            choices = listOf("Keep", "Side Quest", "The Vault").map { TriageChoice(it) {} },
            onOpen = {}
        )
    }
}
