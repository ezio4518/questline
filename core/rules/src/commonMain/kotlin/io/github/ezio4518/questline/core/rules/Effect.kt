package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.ChecklistItem
import io.github.ezio4518.questline.core.model.ChecklistItemId
import io.github.ezio4518.questline.core.model.DayRecord
import io.github.ezio4518.questline.core.model.DayState
import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.core.model.PushEvent
import io.github.ezio4518.questline.core.model.PushEventId
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskId
import kotlinx.datetime.LocalDate

/** What should happen after a decision. The rules only list effects. The app carries them out. */
sealed interface Effect {
    /** A change to stored data. All changes of one decision belong in one transaction. */
    sealed interface Change : Effect

    /** Something for the user to see. */
    sealed interface Show : Effect
}

data class SaveTask(val task: Task) : Effect.Change

data class DeleteTask(val id: TaskId) : Effect.Change

data class AddPush(val push: PushEvent) : Effect.Change

/** Only Undo uses it. */
data class RemovePush(val id: PushEventId) : Effect.Change

data class SaveItem(val item: ChecklistItem) : Effect.Change

data class DeleteItem(val id: ChecklistItemId) : Effect.Change

data class SaveDay(val day: DayState) : Effect.Change

data class CloseDay(val record: DayRecord) : Effect.Change

/** "This was a Main Quest. Push to tomorrow?" */
data class AskToConfirmPush(val id: TaskId) : Effect.Show

/** The sheet that stays until the user picks one of the four choices. */
data class AskFinalBoss(val id: TaskId) : Effect.Show

/** @property doneToday how many tasks of the day are done now, this one included. */
data class CelebrateDone(val id: TaskId, val outcome: Outcome, val doneToday: Int) : Effect.Show

data class CelebrateCleanSweep(val mainCount: Int) : Effect.Show

/** The tasks that were moved to today, under the day they came from. */
data class ShowCatchUp(val tasksByDay: Map<LocalDate, List<TaskId>>, val missedDays: Int) :
    Effect.Show

data class Refuse(val reason: Refusal) : Effect.Show

enum class Refusal {
    TITLE_BLANK,
    TITLE_TOO_LONG,
    ESTIMATE_OUT_OF_RANGE,
    DATE_IN_PAST,
    CHECKLIST_FULL
}

/** The state after [effects]. */
fun State.after(effects: List<Effect>): State = effects.filterIsInstance<Effect.Change>()
    .fold(this) { state, change -> state.after(change) }

private fun State.after(change: Effect.Change): State = when (change) {
    is SaveTask -> copy(tasks = tasks.filterNot { it.id == change.task.id } + change.task)
    is DeleteTask -> copy(tasks = tasks.filterNot { it.id == change.id })
    is AddPush -> copy(pushes = pushes + change.push)
    is RemovePush -> copy(pushes = pushes.filterNot { it.id == change.id })
    is SaveItem -> copy(checklist = checklist.filterNot { it.id == change.item.id } + change.item)
    is DeleteItem -> copy(checklist = checklist.filterNot { it.id == change.id })
    is SaveDay -> copy(day = change.day)
    is CloseDay ->
        copy(records = records.filterNot { it.date == change.record.date } + change.record)
}
