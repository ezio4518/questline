package io.github.ezio4518.questline.feature.panel

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.ezio4518.questline.feature.components.DateForm
import io.github.ezio4518.questline.feature.prompts.ConfirmPushContent
import io.github.ezio4518.questline.feature.prompts.FinalBossContent
import io.github.ezio4518.questline.feature.prompts.Prompt
import io.github.ezio4518.questline.feature.prompts.PromptAnswer

/** The open question. Final Boss ignores [PromptAnswer.Close]. */
@Composable
internal fun PanelPrompt(
    prompt: Prompt,
    onAnswer: (PromptAnswer) -> Unit,
    modifier: Modifier = Modifier
) {
    val close = { onAnswer(PromptAnswer.Close) }
    PanelSheet(close, modifier) {
        when (prompt) {
            is Prompt.ConfirmPush -> ConfirmPushContent(
                title = prompt.title,
                onPush = { onAnswer(PromptAnswer.Push(prompt.id)) },
                onKeep = close
            )

            is Prompt.FinalBoss -> FinalBossContent(
                prompt = prompt,
                onChoice = { onAnswer(PromptAnswer.Choose(prompt.id, it)) }
            )

            is Prompt.PickDate -> DateForm(
                selected = prompt.planned,
                first = prompt.today,
                onPick = { onAnswer(PromptAnswer.Date(prompt.id, it)) },
                onDismiss = close
            )
        }
    }
}
