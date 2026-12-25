package io.github.ezio4518.questline.feature.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import io.github.ezio4518.questline.feature.components.DateForm
import io.github.ezio4518.questline.feature.prompts.ConfirmPushContent
import io.github.ezio4518.questline.feature.prompts.FinalBossContent
import io.github.ezio4518.questline.feature.prompts.Prompt
import io.github.ezio4518.questline.feature.prompts.PromptAnswer

private const val SCRIM = 0.6f

/**
 * The open question, inside the panel. Android opens sheets and dialogs only above a screen of the
 * app, and there may be none.
 */
@Composable
internal fun PanelPrompt(
    prompt: Prompt,
    onAnswer: (PromptAnswer) -> Unit,
    modifier: Modifier = Modifier
) {
    val close = { onAnswer(PromptAnswer.Close) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = SCRIM))
            // The rows below must not get the touches. Final Boss ignores Close.
            .pointerInput(prompt) { detectTapGestures { close() } }
            .windowInsetsPadding(panelInsets),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().pointerInput(Unit) { detectTapGestures {} },
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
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
}
