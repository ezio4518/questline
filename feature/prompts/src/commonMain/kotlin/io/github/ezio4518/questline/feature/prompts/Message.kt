package io.github.ezio4518.questline.feature.prompts

import androidx.compose.runtime.Immutable
import io.github.ezio4518.questline.core.data.Decision
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.CelebrateCleanSweep
import io.github.ezio4518.questline.core.rules.CelebrateDone
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.Effect
import io.github.ezio4518.questline.core.rules.Refuse
import io.github.ezio4518.questline.core.rules.SaveTask
import io.github.ezio4518.questline.core.words.Words
import io.github.ezio4518.questline.core.words.addedTo
import io.github.ezio4518.questline.core.words.addedToVault
import io.github.ezio4518.questline.core.words.movedTo
import io.github.ezio4518.questline.core.words.refusal
import io.github.ezio4518.questline.core.words.wasPushed
import io.github.ezio4518.questline.core.words.wasSentToVault
import io.github.ezio4518.questline.feature.components.Cheer
import kotlinx.datetime.LocalDate

/**
 * One line at the bottom of the screen.
 *
 * @property undo what the Undo button takes back, or null without one.
 * @property finished the title of the task when this celebrates one, or null.
 */
@Immutable
class Message(val undo: Decision?, val finished: String? = null, val text: (Words) -> String)

/** What to say about a decision. Null when the screen shows it already, or nothing changed. */
internal fun Decision.message(): Message? {
    val refused = effects.firstNotNullOfOrNull { it as? Refuse }
    return when {
        refused != null -> Message(undo = null) { it.refusal(refused.reason) }
        effects.none { it is Effect.Change } -> null
        else -> textAfter(command)?.let { Message(undo = this, finishedTitle(), it) }
    }
}

/** What the screen celebrates, or null. */
internal fun Decision.cheer(): Cheer? =
    effects.firstNotNullOfOrNull { it as? CelebrateDone }?.let { done ->
        Cheer(done.outcome, isSweep = effects.any { it is CelebrateCleanSweep })
    }

private fun Decision.finishedTitle(): String? =
    effects.firstNotNullOfOrNull { it as? CelebrateDone }?.let { done ->
        before.tasks.find { it.id == done.id }?.title
    }

private fun Decision.textAfter(command: Command): ((Words) -> String)? = when (command) {
    is Command.Add -> textAfterAdd(command.task.plannedDate)
    is Command.Complete ->
        effects.firstNotNullOfOrNull { it as? CelebrateDone }?.let { done ->
            { it.win(done.outcome, done.doneToday) }
        }

    is Command.Push -> textAfterPush(command.id)
    is Command.PickDate -> { _ -> movedTo(command.date, today) }
    is Command.MoveAllToToday -> { _ -> movedTo(today, today) }
    is Command.SendToVault, is Command.SendAllToVault -> { words -> words.wasSentToVault() }
    is Command.LetGo -> { words -> words.wasLetGo }
    is Command.Delete -> { words -> words.wasDeleted }
    is Command.RemoveItem -> { words -> words.stepWasRemoved }
    is Command.Duplicate -> { words -> words.wasDuplicated }
    else -> null
}

private fun Decision.textAfterAdd(date: LocalDate?): (Words) -> String = when (date) {
    null -> { words -> words.addedToVault() }
    else -> { _ -> addedTo(date, today) }
}

private fun Decision.textAfterPush(id: TaskId): ((Words) -> String)? {
    val old = before.tasks.find { it.id == id }
    val new = effects.firstNotNullOfOrNull { (it as? SaveTask)?.task?.takeIf { it.id == id } }
    val date = new?.plannedDate
    return when {
        // The third push doesn't move the task. The Final Boss sheet opens instead.
        old == null || new == null || date == null || new.needsDecision -> null
        new.pushCount > old.pushCount -> { words ->
            words.wasPushed(new.pushCount, isPromoted = new.isPromotedFrom(old))
        }

        else -> { _ -> movedTo(date, today) }
    }
}

private fun Task.isPromotedFrom(old: Task) = tier == Tier.MAIN && old.tier != Tier.MAIN
