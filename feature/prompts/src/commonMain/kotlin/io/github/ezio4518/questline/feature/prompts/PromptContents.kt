package io.github.ezio4518.questline.feature.prompts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.words.pushedSince
import io.github.ezio4518.questline.core.words.sendToVault
import io.github.ezio4518.questline.feature.components.QuestlineIcons
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing
import kotlinx.datetime.LocalDate

/** Four choices and no way around them. */
@Composable
internal fun FinalBossContent(
    prompt: Prompt.FinalBoss,
    onChoice: (FinalBossChoice) -> Unit,
    modifier: Modifier = Modifier
) {
    val words = QuestlineTheme.words
    SheetColumn(modifier) {
        Text(
            text = words.finalBossTitle,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge
        )
        TaskTitle(prompt.title)
        Text(
            text = "${words.pushedSince(prompt.pushCount, prompt.since, prompt.today)}. " +
                words.finalBossHint,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
        Button(onClick = { onChoice(FinalBossChoice.DO_IT_TODAY) }, modifier = WIDE) {
            ChoiceLabel(words.doItToday, QuestlineIcons.Bolt)
        }
        FilledTonalButton(onClick = { onChoice(FinalBossChoice.PICK_DATE) }, modifier = WIDE) {
            ChoiceLabel(words.pickDate, QuestlineIcons.Event)
        }
        FilledTonalButton(onClick = { onChoice(FinalBossChoice.SEND_TO_VAULT) }, modifier = WIDE) {
            ChoiceLabel(words.sendToVault(), QuestlineIcons.Vault)
        }
        TextButton(onClick = { onChoice(FinalBossChoice.LET_GO) }, modifier = WIDE) {
            Text(words.letGo)
        }
    }
}

@Composable
internal fun ConfirmPushContent(
    title: String,
    onPush: () -> Unit,
    onKeep: () -> Unit,
    modifier: Modifier = Modifier
) {
    val words = QuestlineTheme.words
    SheetColumn(modifier) {
        Text(
            text = words.confirmPush,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge
        )
        TaskTitle(title)
        Text(
            text = words.confirmPushDetail,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
        Row(
            modifier = Modifier.align(Alignment.End),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s)
        ) {
            TextButton(onClick = onKeep) { Text(words.keep) }
            Button(onClick = onPush) { Text(words.push) }
        }
    }
}

private val WIDE = Modifier.fillMaxWidth().heightIn(min = 48.dp)

@Composable
private fun SheetColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        // On a phone held sideways, or with a large font, the choices need more than the height.
        modifier = modifier.verticalScroll(rememberScrollState()).padding(Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
        content = content
    )
}

@Composable
private fun TaskTitle(title: String) {
    Text(
        text = title,
        overflow = TextOverflow.Ellipsis,
        maxLines = 3,
        style = MaterialTheme.typography.bodyLarge
    )
}

@Composable
private fun ChoiceLabel(text: String, icon: ImageVector) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(ButtonDefaults.IconSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null)
        Text(text, textAlign = TextAlign.Center)
    }
}

@Preview
@Composable
private fun FinalBossPreview() {
    val today = LocalDate(2026, 12, 24)
    QuestlineTheme {
        FinalBossContent(
            prompt = Prompt.FinalBoss(
                id = TaskId("preview"),
                title = "Submit visa form",
                pushCount = 3,
                since = LocalDate(2026, 12, 21),
                today = today
            ),
            onChoice = {}
        )
    }
}
