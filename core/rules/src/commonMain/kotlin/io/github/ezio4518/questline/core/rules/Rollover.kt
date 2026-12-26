package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.DayRecord
import io.github.ezio4518.questline.core.model.DayState
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/**
 * Closes the days before today and brings their unfinished tasks along. The alarm at the day
 * boundary and every opening of the app call this, and only the first call of a day does anything.
 *
 * The alarm waits when the user was away for the whole last day. Otherwise a week away would push
 * every task seven times. The gap is settled in one go when the user is back, with one push for
 * each task, and after two missed days the user sees Catch-up.
 *
 * On a day that is open already, a sync can still bring tasks from before it. They come along too,
 * but the closed days stay as they are.
 */
internal fun openDay(userIsHere: Boolean, state: State, context: RuleContext): List<Effect> {
    val today = context.now.today
    val day = if (userIsHere) state.day.seenOn(today) else state.day
    val missedDays = state.day.lastActiveDate?.let { it.daysUntil(today) - 1 }
    val isOpen = state.day.lastRolloverDate?.let { it >= today } ?: false
    val left = state.tasks.filter { it.isLeftFromBefore(today) }.sortedWith(LIST_ORDER)
    val rolled = if (state.settings.autoRollover) rollOver(left, state, context) else emptyList()

    return when {
        isOpen -> if (day == state.day) rolled else rolled + SaveDay(day)
        !userIsHere && (missedDays == null || missedDays > 0) -> emptyList()
        else -> {
            closeDays(state, context.now) +
                rolled +
                SaveDay(day.copy(lastRolloverDate = today)) +
                catchUp(left, missedDays, context.thresholds)
        }
    }
}

internal fun DayState.seenOn(today: LocalDate): DayState {
    val last = lastActiveDate
    return if (last != null && last >= today) this else copy(lastActiveDate = today)
}

/** Main Quest first, then the oldest day, then the user's own order. */
private val LIST_ORDER = compareBy<Task>({ it.tier }, { it.plannedDate }, { it.rank })

private fun rollOver(left: List<Task>, state: State, context: RuleContext): List<Effect> {
    val today = context.now.today
    val (climbing, quiet) = left.partition { it.canClimb }
    val (toVault, staying) = quiet.partition { it.goesBackToVault(context.thresholds) }

    val climbed = climbing.map { it.climbed(state, context.thresholds) }
    val onTop = climbed.placedOnTop(today, state).map(::SaveTask)
    val stayed = staying.map {
        if (it.tier == Tier.BONUS) it.copy(untouchedDays = it.untouchedDays + 1) else it
    }
    return onTop +
        stayed.placedAtBottom(today, state.after(onTop)).map(::SaveTask) +
        toVault.map { SaveTask(it.inVault()) } +
        climbing.mapNotNull { task ->
            task.plannedDate?.let { AddPush(pushEvent(task, it, today, auto = true, context)) }
        } +
        climbed.filter { it.needsDecision }.map { AskFinalBoss(it.id) }
}

/** This rollover ends one more untouched day. */
private fun Task.goesBackToVault(thresholds: Thresholds): Boolean =
    tier == Tier.BONUS && untouchedDays + 1 >= thresholds.bonusToVaultAfterDays

/** Leaving the list is a decision, so nothing of the old count stays. */
internal fun Task.inVault(): Task = copy(
    plannedDate = null,
    pushCount = 0,
    needsDecision = false,
    overdue = false,
    untouchedDays = 0
)

private fun closeDays(state: State, now: Now): List<Effect> {
    val firstOpenDay = state.day.lastRolloverDate ?: return emptyList()
    return state.tasks.mapNotNull { it.plannedDate }
        .filter { it >= firstOpenDay && it < now.today }
        .distinct().sorted()
        .map { state.tasks.dayRecord(it, now) }
        .filter { it.mainTotal > 0 }
        .map(::CloseDay)
}

/**
 * How the Main Quest of [date] stands now. A task that was let go doesn't count. Neither does one
 * that was done on an earlier day, or [date] could start as a Clean sweep.
 */
fun List<Task>.dayRecord(date: LocalDate, now: Now): DayRecord {
    val main = filter { it.tier == Tier.MAIN && it.plannedDate == date }
        .filter { it.status !is TaskStatus.Dropped && !it.wasDoneBefore(date, now) }
    return DayRecord(date, main.size, main.count { it.status is TaskStatus.Done })
}

private fun Task.wasDoneBefore(date: LocalDate, now: Now): Boolean {
    val done = status as? TaskStatus.Done ?: return false
    return now.copy(instant = done.at).today < date
}

/** [missedDays] is null when nothing tells how long the user was away, as after a restore. */
private fun catchUp(left: List<Task>, missedDays: Int?, thresholds: Thresholds): List<Effect> {
    val wasAway = missedDays == null || missedDays >= thresholds.catchUpAfterMissedDays
    if (!wasAway || left.isEmpty()) return emptyList()
    val byDay = left.mapNotNull { task -> task.plannedDate?.let { it to task.id } }
        .sortedBy { (date, _) -> date }
        .groupBy({ (date, _) -> date }, { (_, id) -> id })
    return listOf(ShowCatchUp(byDay, missedDays ?: 0))
}
