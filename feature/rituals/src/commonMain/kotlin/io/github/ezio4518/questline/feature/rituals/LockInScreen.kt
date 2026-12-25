package io.github.ezio4518.questline.feature.rituals

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.ezio4518.questline.core.model.Ritual
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.words.longText
import io.github.ezio4518.questline.core.words.plannedTimeText
import io.github.ezio4518.questline.feature.components.TaskAction
import io.github.ezio4518.questline.feature.components.TriageChoice
import io.github.ezio4518.questline.feature.components.TriageRow
import io.github.ezio4518.questline.feature.components.rememberSectionDrag
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing
import io.github.ezio4518.questline.feature.components.tierList

/** Decide on what yesterday left, put the day in order, and go. */
@Composable
fun LockInScreen(
    state: LockInState,
    onAction: (TaskAction) -> Unit,
    onKeep: (TaskId) -> Unit,
    onFinish: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    messageBar: @Composable () -> Unit = {}
) {
    val words = QuestlineTheme.words
    val listState = rememberLazyListState()
    val drag = rememberSectionDrag(state.tiers, listState) { task, tier, below ->
        onAction(TaskAction.Move(task.id, tier, below?.id))
        true
    }
    val planned = plannedTimeText(state.plannedMin).takeIf { state.plannedMin > 0 }
    RitualFrame(
        title = words.rituals.name(Ritual.LOCK_IN),
        detail = listOfNotNull(state.date.longText(), planned).joinToString(" · "),
        finish = words.rituals.lockInDone,
        onFinish = onFinish,
        onClose = onClose,
        messageBar = messageBar,
        modifier = modifier,
        listState = listState
    ) {
        if (state.carried.isNotEmpty()) {
            heading(words.rituals.carriedOver)
            items(state.carried, { "carried ${it.id.value}" }, { "triage" }) { task ->
                TriageRow(
                    task = task,
                    choices = listOfNotNull(
                        TriageChoice(words.keep) { onKeep(task.id) },
                        TriageChoice(words.tier(Tier.SIDE)) {
                            onKeep(task.id)
                            onAction(TaskAction.Move(task.id, Tier.SIDE))
                        }.takeIf { task.tier == Tier.MAIN },
                        TriageChoice(words.vault) { onAction(TaskAction.SendToVault(task.id)) }
                    ),
                    onOpen = { onAction(TaskAction.Open(task.id)) },
                    modifier = Modifier.animateItem().padding(bottom = Spacing.s)
                )
            }
        }
        for (tier in state.tiers) tierList(tier.key, drag, onAction)
    }
}
