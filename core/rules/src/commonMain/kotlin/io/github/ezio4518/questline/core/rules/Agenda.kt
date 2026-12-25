package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import kotlin.time.Instant

/** Something that the app says by itself, while nobody has it open. */
sealed interface Notice {
    /** @property pushAsks whether a push needs an answer first, which only the app can ask for. */
    data class Reminder(val task: Task, val pushAsks: Boolean = false) : Notice
}

/** A [notice] and when it is due. */
data class Planned(val at: Instant, val notice: Notice)

/**
 * All that the app has to say about [state], also what was due earlier today. A snoozed task has
 * the time in [snoozed] in place of its own.
 */
fun agenda(
    state: State,
    now: Now,
    snoozed: Map<TaskId, Instant> = emptyMap(),
    thresholds: Thresholds = Thresholds()
): List<Planned> = state.tasks.filter { it.status == TaskStatus.Open }.mapNotNull { task ->
    val date = task.plannedDate ?: return@mapNotNull null
    // A task that went to another day is reminded of there, at its own time.
    val later = snoozed[task.id]?.takeIf { date <= now.today }
    // The reminder of a day that is over would come much too late, as after days with no power.
    val own = task.reminderTime?.takeIf { date >= now.today }?.let { now.instantAt(date, it) }
    val asks = task.tier == Tier.MAIN || task.climbed(state, thresholds).needsDecision
    (later ?: own)?.let { Planned(it, Notice.Reminder(task, pushAsks = asks)) }
}.sortedBy { it.at }
