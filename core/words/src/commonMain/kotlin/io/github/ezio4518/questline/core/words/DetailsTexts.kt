package io.github.ezio4518.questline.core.words

import io.github.ezio4518.questline.core.model.PushEvent
import io.github.ezio4518.questline.core.model.Task
import kotlinx.datetime.LocalDate

/** The texts of the screen with all of one task. They are plain, and the same in every wording. */
object DetailsTexts {
    const val TITLE = "Title"
    const val DETAILS = "Details"
    const val PLANNED = "Planned for"
    const val DUE_DATE = "Due date"
    const val REMINDER = "Reminder"
    const val ESTIMATE = "Estimate"
    const val REPEAT = "Repeat"
    const val NONE = "None"
    const val NOTES = "Notes"
    const val ADD_NOTES = "Add notes"
    const val NOTES_TOO_LONG = "Notes can have ${Task.MAX_NOTES_LENGTH} characters at most"
    const val CHECKLIST = "Checklist"
    const val ADD_STEP = "Add a step"
    const val PUSH_HISTORY = "Push history"
}

/** `Pushed from Mon 21 Dec`, or `Not finished on Mon 21 Dec` when the day did it. */
fun PushEvent.text(today: LocalDate): String {
    val from = fromDate.inSentence(today)
    return when {
        !auto -> "Pushed from $from"
        ' ' in from -> "Not finished on $from"
        else -> "Not finished $from"
    }
}
