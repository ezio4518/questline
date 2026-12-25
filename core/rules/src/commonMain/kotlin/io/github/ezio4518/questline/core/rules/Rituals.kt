package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.DayState
import io.github.ezio4518.questline.core.model.Ritual
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import kotlin.time.Duration.Companion.hours
import kotlinx.datetime.LocalDate

/** Today offers Lock in for this long after waking up. */
private val MORNING = 6.hours

/** Today offers Wrap-up from this long before going to sleep. */
private val EVENING = 3.hours

/** The ritual that fits the time of day, unless it was done or there is nothing to look at. */
fun ritualFor(state: State, now: Now): Ritual? {
    val today = now.today
    val open = state.tasks.unfinishedToday(today)
    val evening = now.instantAt(today, state.settings.sleep) - EVENING
    val noon = now.instantAt(today, state.settings.wake) + MORNING
    return when {
        now.instant >= evening -> Ritual.WRAP_UP.takeIf {
            state.day.lastWrapUpDate != today &&
                (open.isNotEmpty() || state.tasks.doneToday(now).isNotEmpty())
        }

        now.instant < noon ->
            Ritual.LOCK_IN.takeIf { state.day.lastLockInDate != today && open.isNotEmpty() }

        else -> null
    }
}

/**
 * What an earlier day left to today, Main Quest first. A task in Final Boss is not in it, because
 * that has its own question. Neither is Bonus, which moves along without a word.
 */
fun List<Task>.carriedOver(today: LocalDate): List<Task> = unfinishedToday(today).filter {
    !it.needsDecision && (it.isLeftFromBefore(today) || it.pushCount > 0 || it.overdue)
}

/** The open tasks of today that somebody has to decide on in the evening. */
fun List<Task>.unfinishedToday(today: LocalDate): List<Task> =
    openToday(Tier.MAIN, today) + openToday(Tier.SIDE, today)

/** The latest one first. */
fun List<Task>.doneToday(now: Now): List<Task> = this
    .mapNotNull { task -> (task.status as? TaskStatus.Done)?.let { task to it.at } }
    .filter { (_, at) -> now.copy(instant = at).today == now.today }
    .sortedByDescending { (_, at) -> at }
    .map { (task, _) -> task }

internal fun DayState.finished(ritual: Ritual, today: LocalDate): DayState = when (ritual) {
    Ritual.LOCK_IN -> copy(lastLockInDate = today)
    Ritual.WRAP_UP -> copy(lastWrapUpDate = today)
}
