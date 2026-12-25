package io.github.ezio4518.questline.feature.details

import androidx.compose.runtime.Immutable
import io.github.ezio4518.questline.core.data.Snapshot
import io.github.ezio4518.questline.core.model.ChecklistItem
import io.github.ezio4518.questline.core.model.PushEvent
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.rules.TaskDetails
import io.github.ezio4518.questline.core.rules.details
import io.github.ezio4518.questline.core.rules.of
import io.github.ezio4518.questline.feature.components.TaskRowState
import io.github.ezio4518.questline.feature.components.toRowState
import kotlinx.datetime.LocalDate

@Immutable
sealed interface DetailsState {
    /** The task was deleted. */
    data object Gone : DetailsState

    /**
     * @property plannedDate null while the task is in the Vault.
     * @property pushes the latest one first.
     */
    data class Shown(
        val today: LocalDate,
        val task: TaskRowState,
        val details: TaskDetails,
        val plannedDate: LocalDate?,
        val steps: List<ChecklistItem> = emptyList(),
        val pushes: List<PushEvent> = emptyList()
    ) : DetailsState
}

internal fun detailsState(id: TaskId, snapshot: Snapshot, pushes: List<PushEvent>): DetailsState {
    val (state, now) = snapshot
    val task = state.tasks.find { it.id == id } ?: return DetailsState.Gone
    return DetailsState.Shown(
        today = now.today,
        task = task.toRowState(now.today),
        details = task.details,
        plannedDate = task.plannedDate,
        steps = state.checklist.of(id),
        pushes = pushes.sortedByDescending { it.at }
    )
}
