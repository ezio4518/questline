package io.github.ezio4518.questline.feature.prompts

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing
import kotlinx.coroutines.delay

private const val SHOWN_MS = 5_000L

/** Says [message] for 5 seconds, or longer for somebody who set their phone to need more time. */
@Composable
fun MessageBar(
    message: Message?,
    onUndo: (Message) -> Unit,
    onTimeUp: (Message) -> Unit,
    modifier: Modifier = Modifier
) {
    if (message == null) return
    val words = QuestlineTheme.words
    val currentOnTimeUp by rememberUpdatedState(onTimeUp)
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(message, accessibility) {
        val time = accessibility?.calculateRecommendedTimeoutMillis(
            originalTimeoutMillis = SHOWN_MS,
            containsText = true,
            containsControls = message.undo != null
        )
        delay(time ?: SHOWN_MS)
        currentOnTimeUp(message)
    }
    Snackbar(
        modifier = modifier
            .padding(horizontal = Spacing.l, vertical = Spacing.s)
            .semantics { liveRegion = LiveRegionMode.Polite },
        action = message.undo?.let {
            { TextButton(onClick = { onUndo(message) }) { Text(words.undo) } }
        },
        shape = MaterialTheme.shapes.small,
        containerColor = if (message.finished == null) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            QuestlineTheme.signals.doneContainer.compositeOver(MaterialTheme.colorScheme.background)
        },
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        if (message.finished == null) {
            Text(message.text(words))
        } else {
            Win(message.text(words), message.finished)
        }
    }
}

@Composable
private fun Win(text: String, title: String) {
    Column {
        Text(
            text = text,
            color = QuestlineTheme.signals.done,
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = title,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
