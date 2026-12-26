package io.github.ezio4518.questline.feature.today

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import io.github.ezio4518.questline.feature.components.Fold
import io.github.ezio4518.questline.feature.components.TaskAction
import io.github.ezio4518.questline.feature.components.TaskRowState
import io.github.ezio4518.questline.feature.components.taskRows
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme

/** What got done today, below a line that folds it away. */
fun LazyListScope.doneToday(
    tasks: List<TaskRowState>,
    isOpen: Boolean,
    onToggle: () -> Unit,
    onAction: (TaskAction) -> Unit
) {
    if (tasks.isEmpty()) return
    item(key = "done", contentType = "fold") {
        Fold(
            text = "${QuestlineTheme.words.doneToday} · ${tasks.size}",
            isOpen = isOpen,
            onToggle = onToggle,
            color = QuestlineTheme.signals.done,
            modifier = Modifier.animateItem()
        )
    }
    if (isOpen) taskRows(tasks, onAction)
}
