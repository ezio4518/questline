package io.github.ezio4518.questline.core.words

import io.github.ezio4518.questline.core.model.NoticeProblem

/** The texts around notifications. They are plain in every wording mode. */
object NoticeTexts {
    const val TITLE = "Notifications"
    const val REMINDERS = "Reminders"
    const val SNOOZE = "Snooze 1h"

    const val ALLOWED = "Allowed"
    const val BLOCKED = "Blocked"
    const val ON_THIS_PHONE = "On this phone"
    const val ON_THIS_PHONE_DETAIL = "Your phone has to let the app show them."

    const val EXACT = "On the minute"
    const val EXACT_ON = "Yes"
    const val EXACT_OFF = "Can be late"
    const val EXACT_DETAIL = "Allow alarms, or a reminder can be 10 minutes late."

    fun problem(problem: NoticeProblem): String = when (problem) {
        NoticeProblem.BLOCKED -> "Your reminders can't ring. Tap to allow notifications."
        NoticeProblem.LATE -> "Your reminders can be late. Tap to allow alarms."
    }
}
