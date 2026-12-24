package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.ChecklistItem
import io.github.ezio4518.questline.core.model.ChecklistItemId
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskId

/** The checklist of one task, from top to bottom. */
fun List<ChecklistItem>.of(taskId: TaskId): List<ChecklistItem> =
    filter { it.taskId == taskId }.sortedBy { it.rank }

internal fun addItem(task: Task, title: String, state: State, context: RuleContext): List<Effect> {
    val items = state.checklist.of(task.id)
    return when {
        title.isBlank() -> listOf(Refuse(Refusal.TITLE_BLANK))
        items.size >= ChecklistItem.MAX_PER_TASK -> listOf(Refuse(Refusal.CHECKLIST_FULL))
        else -> {
            val item = ChecklistItem(
                id = ChecklistItemId(context.newId()),
                taskId = task.id,
                title = title,
                rank = rankBetween(items.lastOrNull()?.rank, null)
            )
            listOf(SaveItem(item)) + task.touched()
        }
    }
}

internal fun decideForItem(command: Command.OnItem, state: State): List<Effect> {
    val item = state.checklist.find { it.id == command.id }
    val task = item?.let { state.openTask(it.taskId) }
    if (item == null || task == null) return emptyList()

    val change = when (command) {
        is Command.TickItem -> SaveItem(item.copy(done = command.done))
        is Command.RemoveItem -> DeleteItem(item.id)
    }
    return listOf(change) + task.touched()
}

/** Working on its checklist is a change to a Bonus task, so its quiet days start again. */
private fun Task.touched(): List<Effect> =
    if (untouchedDays == 0) emptyList() else listOf(SaveTask(copy(untouchedDays = 0)))

/** The same checklist for another task, with nothing ticked. */
internal fun State.freshChecklist(from: TaskId, to: TaskId, context: RuleContext): List<Effect> =
    checklist.of(from).map {
        SaveItem(it.copy(id = ChecklistItemId(context.newId()), taskId = to, done = false))
    }

/**
 * A deleted task takes its checklist along. Its push history stays, because that is a log. In a
 * series, the next repeat is tied to the one before, so the series stays in one piece.
 */
internal fun State.deleted(id: TaskId): List<Effect> {
    val before = find(id)?.repeatOf
    val next = tasks.filter { it.repeatOf == id }.map { SaveTask(it.copy(repeatOf = before)) }
    return checklist.of(id).map { DeleteItem(it.id) } + next + DeleteTask(id)
}
