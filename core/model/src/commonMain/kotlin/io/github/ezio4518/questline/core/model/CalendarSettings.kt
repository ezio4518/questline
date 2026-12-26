package io.github.ezio4518.questline.core.model

/**
 * @property isOn off until the user asks for it, because it needs a permission first.
 * @property chosen the calendars to show, or null for the main one of each account.
 * @property isOffered whether Today tells a user who has it off that there is one. It ends with the
 * first answer.
 */
data class CalendarSettings(
    val isOn: Boolean = false,
    val chosen: Set<CalendarId>? = null,
    val isOffered: Boolean = true
) {
    /** The user knows about it from now on, whatever the answer is. */
    fun answered(isOn: Boolean): CalendarSettings = copy(isOn = isOn, isOffered = false)

    /** Without a calendar to show, the whole thing is off. An empty day would look like a free one. */
    fun choose(calendars: Set<CalendarId>): CalendarSettings =
        if (calendars.isEmpty()) copy(isOn = false, chosen = null) else copy(chosen = calendars)
}
