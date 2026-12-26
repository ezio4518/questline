package io.github.ezio4518.questline.core.words

import io.github.ezio4518.questline.core.model.NoticeKind
import io.github.ezio4518.questline.core.model.NoticeProblem
import io.github.ezio4518.questline.core.model.Ritual

/** The texts around notifications. They are plain in every wording mode. */
object NoticeTexts {
    const val TITLE = "Notifications"
    const val REMINDERS = "Reminders"
    const val PANEL = "Edge panel stopped"
    const val PANEL_STOPPED = "Panel got switched off by your phone. Fix it?"
    const val FIX = "Fix"
    const val EVENTS = "Before a meeting"
    const val CALENDAR = "Calendar stopped"
    const val CALENDAR_STOPPED = "Questline can't see your meetings any more."
    const val RECONNECT = "Reconnect"
    const val SNOOZE = "Snooze 1h"

    const val ALLOWED = "Allowed"
    const val BLOCKED = "Blocked"
    const val ON_THIS_PHONE = "On this phone"
    const val ON_THIS_PHONE_DETAIL = "Your phone has to let the app show them."

    const val EXACT = "On the minute"
    const val EXACT_ON = "Yes"
    const val EXACT_OFF = "Can be late"
    const val EXACT_DETAIL = "Allow alarms, or a reminder can be 10 minutes late."

    fun name(kind: NoticeKind, words: Words): String = when (kind) {
        NoticeKind.REMINDER -> REMINDERS
        NoticeKind.LOCK_IN -> words.rituals.name(Ritual.LOCK_IN)
        NoticeKind.WRAP_UP -> words.rituals.name(Ritual.WRAP_UP)
        NoticeKind.FINAL_BOSS -> words.notices.finalBoss
        NoticeKind.EVENT_SOON -> EVENTS
        NoticeKind.CALENDAR_BROKEN -> CALENDAR
        NoticeKind.PANEL_STOPPED -> PANEL
    }

    fun detail(kind: NoticeKind): String = when (kind) {
        NoticeKind.REMINDER -> "At the time that you set for a task"
        NoticeKind.LOCK_IN -> "Half an hour after you wake up"
        NoticeKind.WRAP_UP -> "An hour before you sleep"
        NoticeKind.FINAL_BOSS -> "In the morning, when a task needs a decision"
        NoticeKind.EVENT_SOON -> "10 minutes before it starts"
        NoticeKind.CALENDAR_BROKEN -> "In the morning, when the app may not read it any more"
        NoticeKind.PANEL_STOPPED -> "Once a day at most"
    }

    fun problem(problem: NoticeProblem): String = when (problem) {
        NoticeProblem.BLOCKED -> "Your reminders can't ring. Tap to allow notifications."
        NoticeProblem.LATE -> "Your reminders can be late. Tap to allow alarms."
    }
}
