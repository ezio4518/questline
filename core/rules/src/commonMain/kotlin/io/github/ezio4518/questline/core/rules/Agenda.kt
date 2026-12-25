package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.datetime.daysUntil

/** After waking up. */
private val LOCK_IN_AFTER = 30.minutes

/** Before going to sleep. */
private val WRAP_UP_BEFORE = 1.hours

/**
 * All that the app has to say about [state], also what was due earlier today. A snoozed task has
 * the time in [snoozed] in place of its own.
 */
fun agenda(
    state: State,
    now: Now,
    snoozed: Map<TaskId, Instant> = emptyMap(),
    thresholds: Thresholds = Thresholds()
): List<Planned> =
    (reminders(state, now, snoozed, thresholds) + nudges(state, now, thresholds)).sortedBy { it.at }

private fun reminders(
    state: State,
    now: Now,
    snoozed: Map<TaskId, Instant>,
    thresholds: Thresholds
): List<Planned> = state.tasks.filter { it.status == TaskStatus.Open }.mapNotNull { task ->
    val date = task.plannedDate ?: return@mapNotNull null
    // A task that went to another day is reminded of there, at its own time.
    val later = snoozed[task.id]?.takeIf { date <= now.today }
    // The reminder of a day that is over would come much too late, as after days with no power.
    val own = task.reminderTime?.takeIf { date >= now.today }?.let { now.instantAt(date, it) }
    val asks = task.tier == Tier.MAIN || task.climbed(state, thresholds).needsDecision
    (later ?: own)?.let { Planned(it, Notice.Reminder(task, pushAsks = asks)) }
}

/** Only for today, because the next day brings its own. They stop when the user stays away. */
private fun nudges(state: State, now: Now, thresholds: Thresholds): List<Planned> {
    val today = now.today
    val daysAway = state.day.lastActiveDate?.daysUntil(today)
    if (daysAway == null || daysAway > thresholds.nudgesStopAfterDays) return emptyList()

    val open = state.tasks.unfinishedToday(today)
    val done = state.tasks.doneToday(now).size
    val bosses = open.filter { it.needsDecision }.map { it.title }
    val wake = now.instantAt(today, state.settings.wake)
    val sleep = now.instantAt(today, state.settings.sleep)
    return buildList {
        if (bosses.isNotEmpty()) add(Planned(wake, Notice.FinalBoss(bosses), wake + MORNING))
        if (open.isNotEmpty() && state.day.lastLockInDate != today) {
            val lockIn = Notice.LockIn(main = open.count { it.tier == Tier.MAIN })
            add(Planned(wake + LOCK_IN_AFTER, lockIn, wake + MORNING))
        }
        if (open.size + done > 0 && state.day.lastWrapUpDate != today) {
            add(Planned(sleep - WRAP_UP_BEFORE, Notice.WrapUp(done, open.size), sleep))
        }
    }
}
