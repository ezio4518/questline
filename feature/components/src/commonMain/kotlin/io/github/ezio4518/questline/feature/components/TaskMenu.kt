package io.github.ezio4518.questline.feature.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme

/** The three dots of a row. TalkBack doesn't stop here, because it has the actions on the row. */
@Composable
internal fun TaskMenu(
    actions: List<TaskAction>,
    onAction: (TaskAction) -> Unit,
    modifier: Modifier = Modifier
) {
    var isOpen by remember { mutableStateOf(false) }
    Box(modifier) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clearAndSetSemantics {}
                .clickable { isOpen = true },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = QuestlineIcons.More,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            for (action in actions) {
                DropdownMenuItem(
                    text = { Text(QuestlineTheme.words.label(action)) },
                    onClick = {
                        isOpen = false
                        onAction(action)
                    },
                    leadingIcon = { Icon(action.icon, contentDescription = null) }
                )
            }
        }
    }
}

private val TaskAction.icon: ImageVector
    get() = when (this) {
        is TaskAction.ChangeDone -> QuestlineIcons.Check
        is TaskAction.Push -> QuestlineIcons.Forward
        is TaskAction.PlanToday -> QuestlineIcons.Bolt
        is TaskAction.PickDate -> QuestlineIcons.Event
        is TaskAction.SendToVault -> QuestlineIcons.Vault
        is TaskAction.Move -> QuestlineIcons.Swap
        is TaskAction.Duplicate -> QuestlineIcons.Copy
        is TaskAction.Delete -> QuestlineIcons.Delete
    }
