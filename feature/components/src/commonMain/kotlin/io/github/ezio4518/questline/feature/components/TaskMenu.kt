package io.github.ezio4518.questline.feature.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme

/** Everything that can be done to [task]. [description] is the one of [RowMenu]. */
@Composable
fun TaskMenu(
    task: TaskRowState,
    onAction: (TaskAction) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null
) {
    val words = QuestlineTheme.words
    val items = task.menu.map { action ->
        RowMenuItem(words.label(action), action.icon) { onAction(action) }
    }
    RowMenu(items, description, modifier)
}

private val TaskAction.icon: ImageVector
    get() = when (this) {
        is TaskAction.Open -> QuestlineIcons.Forward
        is TaskAction.ChangeDone -> QuestlineIcons.Check
        is TaskAction.Push -> QuestlineIcons.Forward
        is TaskAction.PlanToday -> QuestlineIcons.Bolt
        is TaskAction.PickDate -> QuestlineIcons.Event
        is TaskAction.SendToVault -> QuestlineIcons.Vault
        is TaskAction.Move -> QuestlineIcons.Swap
        is TaskAction.Duplicate -> QuestlineIcons.Copy
        is TaskAction.Delete -> QuestlineIcons.Delete
    }
