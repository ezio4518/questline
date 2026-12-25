package io.github.ezio4518.questline.feature.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ezio4518.questline.feature.today.TodayRoute
import org.koin.compose.viewmodel.koinViewModel

/** The whole app below the theme: the screens, the questions above them and the message bar. */
@Composable
fun QuestlineShell(modifier: Modifier = Modifier, prompts: PromptsViewModel = koinViewModel()) {
    val message by prompts.message.collectAsStateWithLifecycle()
    TodayRoute(
        viewModel = koinViewModel(),
        onAction = prompts::act,
        messageBar = { MessageBar(message, prompts::undo, prompts::forget) },
        modifier = modifier
    )
    Prompts()
}
