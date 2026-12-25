package io.github.ezio4518.questline.feature.prompts

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import io.github.ezio4518.questline.feature.components.DateDialog

/** The open question, above whatever screen is there. */
@Composable
fun Prompts(prompt: Prompt?, onAnswer: (PromptAnswer) -> Unit, modifier: Modifier = Modifier) {
    val close = { onAnswer(PromptAnswer.Close) }
    // Without the key, a second Final Boss would come up in the sheet that is still closing.
    key(prompt?.let { it::class to it.id }) {
        when (prompt) {
            is Prompt.ConfirmPush -> ConfirmPushSheet(
                prompt = prompt,
                onPush = { onAnswer(PromptAnswer.Push(prompt.id)) },
                onKeep = close,
                modifier = modifier
            )

            is Prompt.FinalBoss -> FinalBossSheet(
                prompt = prompt,
                onChoice = { onAnswer(PromptAnswer.Choose(prompt.id, it)) },
                modifier = modifier
            )

            is Prompt.PickDate -> DateDialog(
                selected = prompt.planned,
                first = prompt.today,
                onPick = { onAnswer(PromptAnswer.Date(prompt.id, it)) },
                onDismiss = close,
                modifier = modifier
            )

            null -> Unit
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConfirmPushSheet(
    prompt: Prompt.ConfirmPush,
    onPush: () -> Unit,
    onKeep: () -> Unit,
    modifier: Modifier = Modifier
) {
    ModalBottomSheet(
        onDismissRequest = onKeep,
        modifier = modifier,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        ConfirmPushContent(prompt.title, onPush, onKeep)
    }
}

/** It has no handle, and neither a swipe, a tap outside nor the back gesture closes it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FinalBossSheet(
    prompt: Prompt.FinalBoss,
    onChoice: (FinalBossChoice) -> Unit,
    modifier: Modifier = Modifier
) {
    ModalBottomSheet(
        onDismissRequest = {},
        modifier = modifier,
        sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { it != SheetValue.Hidden }
        ),
        sheetGesturesEnabled = false,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        dragHandle = null,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false)
    ) {
        FinalBossContent(prompt, onChoice)
    }
}
