package io.github.ezio4518.questline.core.model

/** What the app can say by itself. The user can turn each kind off, or on when [startsOn] is false. */
enum class NoticeKind(val startsOn: Boolean = true) {
    REMINDER,
    LOCK_IN,
    WRAP_UP,
    FINAL_BOSS,

    /** The phone's calendar app has a notice of its own, and two are too many for most. */
    EVENT_SOON(startsOn = false),
    CALENDAR_BROKEN,
    PANEL_STOPPED;

    companion object {
        val OFF_AT_FIRST: Set<NoticeKind> = entries.filterNot { it.startsOn }.toSet()
    }
}
