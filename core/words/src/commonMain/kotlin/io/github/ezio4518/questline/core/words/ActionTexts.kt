package io.github.ezio4518.questline.core.words

import io.github.ezio4518.questline.core.model.ChecklistItem
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.Refusal
import kotlinx.datetime.LocalDate

// Texts that are the same sentence in every wording, around a word that is not.

fun Words.moveTo(tier: Tier): String = "Move to ${tier(tier)}"

fun Words.sendToVault(): String = "Move to $vault"

fun Words.wasSentToVault(): String = "Moved to $vault"

fun Words.addedToVault(): String = "Added to $vault"

fun movedTo(date: LocalDate, today: LocalDate): String = "Moved to ${date.inSentence(today)}"

fun addedTo(date: LocalDate, today: LocalDate): String = "Added to ${date.inSentence(today)}"

/** `↻2 Ghosting it 👀 · now in Main Quest`. */
fun Words.wasPushed(count: Int, isPromoted: Boolean): String {
    val badge = "↻$count ${pushBadge(count)}"
    return if (isPromoted) "$badge · now in ${tier(Tier.MAIN)}" else badge
}

/** `Pushed 3 times since Mon`. After a week the day alone could be any Monday. */
fun Words.pushedSince(count: Int, since: LocalDate?, today: LocalDate): String = if (since ==
    null
) {
    pushedTimes(count)
} else {
    "${pushedTimes(count)} since ${since.shortSeenFrom(today)}"
}

fun Words.refusal(reason: Refusal): String = when (reason) {
    Refusal.TITLE_BLANK -> "A title can't be empty"
    Refusal.TITLE_TOO_LONG -> titleTooLong
    Refusal.ESTIMATE_OUT_OF_RANGE ->
        "An estimate is ${Task.MIN_ESTIMATE_MIN} minutes to ${minutesText(Task.MAX_ESTIMATE_MIN)}"

    Refusal.DATE_IN_PAST -> "That day is over"
    Refusal.CHECKLIST_FULL -> "A checklist can have ${ChecklistItem.MAX_PER_TASK} items at most"
}
