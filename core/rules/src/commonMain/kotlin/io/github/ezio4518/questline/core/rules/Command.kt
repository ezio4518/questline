package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.ChecklistItemId
import io.github.ezio4518.questline.core.model.EventId
import io.github.ezio4518.questline.core.model.RepeatRule
import io.github.ezio4518.questline.core.model.Ritual
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.Tier
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** Everything that can change the tasks. The app, the panel and notifications all send these. */
sealed interface Command {
    /** The alarm at the day boundary. */
    data object StartDay : Command

    /** The user opened the app or the panel. */
    data object OpenApp : Command

    /** Everything the user does to tasks. */
    sealed interface ByUser : Command

    data class Add(val task: NewTask) : ByUser

    /** Catch-up's "Move all to today". It is no push, because the rollover counted that already. */
    data class MoveAllToToday(val ids: List<TaskId>) : ByUser

    /** Catch-up's "Send all to Vault". */
    data class SendAllToVault(val ids: List<TaskId>) : ByUser

    /** The user went through [ritual] to its end, in [seconds]. */
    data class FinishRitual(val ritual: Ritual, val seconds: Int) : ByUser

    /** A change to one open task. If it is gone or closed by now, nothing happens. */
    sealed interface OnOpenTask : ByUser {
        val id: TaskId
    }

    data class Complete(override val id: TaskId) : OnOpenTask

    /**
     * @property confirmed the user said yes to pushing a Main Quest task.
     * @property toMain the task goes to tomorrow's Main Quest, whatever its tier is today.
     */
    data class Push(
        override val id: TaskId,
        val confirmed: Boolean = false,
        val toMain: Boolean = false
    ) : OnOpenTask

    data class PickDate(override val id: TaskId, val date: LocalDate) : OnOpenTask

    data class SendToVault(override val id: TaskId) : OnOpenTask

    /** Final Boss: "Do it today". */
    data class DoItToday(override val id: TaskId) : OnOpenTask

    /** Final Boss: "Let it go". */
    data class LetGo(override val id: TaskId) : OnOpenTask

    /** A drag inside one day. The task lands below [below], or on top when that is null. */
    data class Move(override val id: TaskId, val tier: Tier, val below: TaskId?) : OnOpenTask

    /**
     * @property change gets the newest details, so it can't take back what another surface changed.
     */
    data class Edit(override val id: TaskId, val change: (TaskDetails) -> TaskDetails) :
        OnOpenTask

    data class AddItem(override val id: TaskId, val title: String) : OnOpenTask

    /** A change to one checklist item of an open task. */
    sealed interface OnItem : ByUser {
        val id: ChecklistItemId
    }

    data class TickItem(override val id: ChecklistItemId, val done: Boolean) : OnItem

    data class RemoveItem(override val id: ChecklistItemId) : OnItem

    /** Takes back a completion. */
    data class Reopen(val id: TaskId) : ByUser

    data class Duplicate(val id: TaskId) : ByUser

    data class Delete(val id: TaskId) : ByUser
}

/** The fields of a task that the user can type. */
data class TaskDetails(
    val title: String,
    val notes: String? = null,
    val dueDate: LocalDate? = null,
    val reminderTime: LocalTime? = null,
    val estimateMin: Int? = null,
    val repeatRule: RepeatRule? = null
) {
    /** Checked before a task is made, so a typing mistake is an answer and not a crash. */
    internal fun problem(): Refusal? = when {
        title.isBlank() -> Refusal.TITLE_BLANK
        title.length > Task.MAX_TITLE_LENGTH -> Refusal.TITLE_TOO_LONG
        estimateMin != null && estimateMin !in Task.MIN_ESTIMATE_MIN..Task.MAX_ESTIMATE_MIN ->
            Refusal.ESTIMATE_OUT_OF_RANGE

        else -> null
    }
}

val Task.details: TaskDetails
    get() = TaskDetails(title, notes, dueDate, reminderTime, estimateMin, repeatRule)

/**
 * @property plannedDate null adds it to the Vault.
 * @property tokenCount how many parts of a quick-add line were understood. No rule looks at it.
 */
data class NewTask(
    val details: TaskDetails,
    val plannedDate: LocalDate?,
    val tier: Tier = Tier.SIDE,
    val linkedEventId: EventId? = null,
    val tokenCount: Int = 0
)

/** A line that names no day belongs to today. */
fun QuickAdd.toNewTask(): NewTask = NewTask(
    details = TaskDetails(
        title = title,
        reminderTime = reminderTime,
        estimateMin = estimateMin,
        repeatRule = repeatRule
    ),
    plannedDate = plannedDate,
    tier = tier,
    tokenCount = tokens.size
)

/** A line that names no day has none. A time or a repeat needs a day, so with one it is today. */
fun QuickAdd.toNewTaskForVault(): NewTask {
    val needsDay = tokens.any { it.kind in NEEDS_DAY }
    return toNewTask().let { if (needsDay) it else it.copy(plannedDate = null) }
}

private val NEEDS_DAY = setOf(QuickAdd.Kind.DATE, QuickAdd.Kind.TIME, QuickAdd.Kind.REPEAT)
