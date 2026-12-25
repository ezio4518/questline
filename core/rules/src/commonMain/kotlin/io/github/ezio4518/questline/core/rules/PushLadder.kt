package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.PushEvent
import io.github.ezio4518.questline.core.model.PushEventId
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.Tier
import kotlinx.datetime.LocalDate

/**
 * One step up the ladder. It changes the count and what follows from it, but not the day.
 *
 * | Push | What happens |
 * |---|---|
 * | 1 | Top of tomorrow, in the same tier |
 * | 2 | Top of tomorrow's Main Quest |
 * | 3 | Final Boss: the user has to decide |
 *
 * Bonus and repeating tasks never climb.
 */
internal fun Task.climbed(state: State, thresholds: Thresholds): Task = when {
    !canClimb -> this
    !state.settings.escalation ->
        copy(overdue = overdue || tier == Tier.MAIN, needsDecision = false)

    else -> {
        val count = (pushCount + 1).coerceAtMost(thresholds.finalBossAtPush)
        copy(
            pushCount = count,
            tier = if (count >= thresholds.promoteAtPush) Tier.MAIN else tier,
            overdue = overdue || tier == Tier.MAIN,
            needsDecision = count >= thresholds.finalBossAtPush
        )
    }
}

internal val Task.canClimb: Boolean
    get() = tier != Tier.BONUS && repeatRule == null

/** The user pushes [task] to tomorrow. It counts, also when the user makes it a Main Quest. */
internal fun push(
    task: Task,
    confirmed: Boolean,
    state: State,
    context: RuleContext,
    toMain: Boolean = false
): List<Effect> {
    val from = task.plannedDate?.takeIf { it <= context.now.today } ?: return emptyList()
    val climbed = task.climbed(state, context.thresholds)
    val to = context.now.tomorrow

    return when {
        climbed.needsDecision -> listOf(
            SaveTask(task.copy(pushCount = climbed.pushCount, needsDecision = true)),
            AskFinalBoss(task.id)
        )

        task.tier == Tier.MAIN && !confirmed -> listOf(AskToConfirmPush(task.id))

        task.canClimb ->
            listOf(
                if (toMain) climbed.copy(tier = Tier.MAIN) else climbed
            ).placedOnTop(to, state).map(::SaveTask) +
                AddPush(pushEvent(task, from, to, auto = false, context))

        else -> listOf(task.copy(untouchedDays = 0)).placedAtBottom(to, state).map(::SaveTask)
    }
}

internal fun pushEvent(
    task: Task,
    from: LocalDate,
    to: LocalDate,
    auto: Boolean,
    context: RuleContext
) = PushEvent(PushEventId(context.newId()), task.id, context.now.instant, from, to, auto)
