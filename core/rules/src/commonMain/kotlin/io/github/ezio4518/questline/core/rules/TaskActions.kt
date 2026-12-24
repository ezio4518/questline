package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import kotlinx.datetime.LocalDate

/** The outcome table of the product spec, section 5. */
fun outcome(dueDate: LocalDate?, today: LocalDate): Outcome = when {
    dueDate == null || today == dueDate -> Outcome.ON_TIME
    today < dueDate -> Outcome.EARLY
    else -> Outcome.LATE
}

internal fun complete(task: Task, state: State, context: RuleContext): List<Effect> {
    val today = context.now.today
    val outcome = outcome(task.dueDate, today)
    val done = SaveTask(task.closed(TaskStatus.Done(context.now.instant, outcome)))
    val repeated = nextRepeat(task, state, context)?.let {
        listOf(SaveTask(it)) + state.freshChecklist(task.id, it.id, context)
    }.orEmpty()
    val changes = listOf(done) + repeated

    val score = state.after(changes).tasks.dayRecord(today, context.now)
    val sweeps = task.tier == Tier.MAIN && task.plannedDate == today && score.isCleanSweep
    val celebrateSweep = if (sweeps && state.day.lastSweepDate != today) {
        listOf(SaveDay(state.day.copy(lastSweepDate = today)), CelebrateCleanSweep(score.mainTotal))
    } else {
        emptyList()
    }
    return changes + CelebrateDone(task.id, outcome) + celebrateSweep
}

/** A finished repeating task leaves a fresh one on its next day. */
private fun nextRepeat(task: Task, state: State, context: RuleContext): Task? {
    val today = context.now.today
    val date = task.repeatRule?.after(maxOf(today, task.plannedDate ?: today)) ?: return null
    val next = task.copy(
        id = TaskId(context.newId()),
        createdAt = context.now.instant,
        dueDate = null,
        untouchedDays = 0,
        repeatOf = task.id
    )
    return listOf(next).placedAtBottom(date, state).single()
}

/**
 * Takes back a completion, and the next repeat that came with it. When that one is closed already,
 * the series has moved on, so this task comes back as a single one.
 */
internal fun reopen(task: Task, state: State, context: RuleContext): List<Effect> {
    if (task.status !is TaskStatus.Done) return emptyList()
    val today = context.now.today
    val (unused, closed) = state.tasks.filter { it.repeatOf == task.id }
        .partition { it.status == TaskStatus.Open }
    val open = task.copy(
        status = TaskStatus.Open,
        repeatRule = task.repeatRule.takeIf { closed.isEmpty() }
    )
    val planned = task.plannedDate
    val back = if (planned != null && planned < today) {
        listOf(open).placedAtBottom(today, state).single()
    } else {
        open
    }
    return listOf(SaveTask(back)) + unused.flatMap { state.deleted(it.id) }
}

/**
 * Picking a day is a decision and not a dodge, so the count starts again. A task that leaves the
 * Vault starts in Side Quest.
 */
internal fun pickDate(
    task: Task,
    date: LocalDate,
    state: State,
    context: RuleContext
): List<Effect> {
    if (date < context.now.today) return listOf(Refuse(Refusal.DATE_IN_PAST))
    val tier = if (task.plannedDate == null) Tier.SIDE else task.tier
    return listOf(task.inVault().copy(tier = tier)).placedAtBottom(date, state).map(::SaveTask)
}

/** It keeps its count, so the next push asks again. */
internal fun doItToday(task: Task, state: State, context: RuleContext): List<Effect> {
    if (!task.needsDecision) return emptyList()
    return listOf(task.copy(tier = Tier.MAIN, needsDecision = false))
        .placedOnTop(context.now.today, state).map(::SaveTask)
}

/**
 * Bonus freezes the count of a task that is dragged into it. Dragged out again, the task starts a
 * fresh one.
 */
internal fun move(task: Task, tier: Tier, below: TaskId?, state: State): List<Effect> {
    if (task.needsDecision) return listOf(AskFinalBoss(task.id))
    val others = state.ranks(task.plannedDate, tier, except = listOf(task)).sorted()
    val above = below?.let { state.find(it) }?.rank
    val next = if (above == null) others.firstOrNull() else others.firstOrNull { it > above }
    val leavesBonus = task.tier == Tier.BONUS && tier != Tier.BONUS
    return listOf(
        SaveTask(
            task.copy(
                tier = tier,
                rank = rankBetween(above, next),
                pushCount = if (leavesBonus) 0 else task.pushCount,
                overdue = task.overdue && tier == Tier.MAIN,
                untouchedDays = 0
            )
        )
    )
}

internal fun edit(task: Task, details: TaskDetails): List<Effect> {
    details.problem()?.let { return listOf(Refuse(it)) }
    val edited = task.with(details).copy(untouchedDays = 0)
    // A task that starts to repeat has no count any more.
    val saved = if (details.repeatRule == null) {
        edited
    } else {
        edited.copy(pushCount = 0, needsDecision = false, overdue = false)
    }
    return listOf(SaveTask(saved))
}

internal fun add(new: NewTask, state: State, context: RuleContext): List<Effect> {
    val date = new.plannedDate
    val refusal = new.details.problem()
        ?: Refusal.DATE_IN_PAST.takeIf { date != null && date < context.now.today }
    if (refusal != null) return listOf(Refuse(refusal))

    val rank = rankBetween(state.ranks(date, new.tier, except = emptyList()).maxOrNull(), null)
    val task = Task(
        id = TaskId(context.newId()),
        title = new.details.title,
        tier = new.tier,
        rank = rank,
        createdAt = context.now.instant,
        plannedDate = date,
        linkedEventId = new.linkedEventId
    )
    return listOf(SaveTask(task.with(new.details)))
}

/** A copy is a new task: open, with no count, and not on a day that is over. */
internal fun duplicate(task: Task, state: State, context: RuleContext): List<Effect> {
    val details = TaskDetails(
        title = task.title,
        notes = task.notes,
        dueDate = task.dueDate,
        reminderTime = task.reminderTime,
        estimateMin = task.estimateMin,
        repeatRule = task.repeatRule
    )
    val date = task.plannedDate?.let { maxOf(it, context.now.today) }
    val added = add(NewTask(details, date, task.tier, task.linkedEventId), state, context)
    return added + added.filterIsInstance<SaveTask>()
        .flatMap { state.freshChecklist(task.id, it.task.id, context) }
}

private fun Task.with(details: TaskDetails): Task = copy(
    title = details.title,
    notes = details.notes,
    dueDate = details.dueDate,
    reminderTime = details.reminderTime,
    estimateMin = details.estimateMin,
    repeatRule = details.repeatRule
)
