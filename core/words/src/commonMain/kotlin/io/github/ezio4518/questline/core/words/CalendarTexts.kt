package io.github.ezio4518.questline.core.words

import io.github.ezio4518.questline.core.model.CalendarProblem

/** The texts around the calendar. They are plain in every wording mode. */
object CalendarTexts {
    const val TITLE = "Calendar"
    const val SHOW = "Show my calendar"
    const val DETAIL =
        "Meetings and free time beside your tasks. They are only read, and never leave your phone."
    const val OFFER = "See your meetings here"
    const val OFFER_DETAIL = "Questline can read this phone's calendar and show your free time."
    const val CONNECT = "Connect"

    /** For an event without a title. */
    const val NO_TITLE = "No title"
    const val MEETINGS = "Meetings"
    const val NO_MEETINGS = "No meetings today"
    const val ALL_DAY = "All day"
    const val OPTIONAL = "Optional"
    const val ADD_PREP = "Add prep task"
    const val OPEN = "Open in calendar"
    const val MAKE_TASK = "Turn into task?"
    const val NO_TASK = "No"

    /** The title of a task that gets the user ready for an event. */
    fun prep(title: String): String = "Prep: $title"

    /** For TalkBack. */
    fun actionsFor(title: String): String = "More for $title"

    fun problem(problem: CalendarProblem): String = when (problem) {
        CalendarProblem.NOT_ALLOWED -> "Calendar needs reconnecting"
        CalendarProblem.NO_CALENDAR -> "This phone has no calendar. Add your Google account."
    }
}
