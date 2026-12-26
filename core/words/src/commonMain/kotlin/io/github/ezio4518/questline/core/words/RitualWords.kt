package io.github.ezio4518.questline.core.words

import io.github.ezio4518.questline.core.model.Ritual

/** The texts of the morning and the evening. They follow the wording mode, like [Words]. */
interface RitualWords {
    fun name(ritual: Ritual): String

    /** Says what the morning ritual is about, on Today and in a notification. */
    fun lockInLine(main: Int, meetings: Int = 0): String

    fun wrapUpLine(done: Int, left: Int): String

    val lockInDone: String

    val wrapUpDone: String get() = "Done for today"
    val carriedOver: String get() = "Carried over"
    val stillOpen: String get() = "Still open"
    val nothingLeft: String get() = "Nothing left"
    val tomorrow: String get() = "Tomorrow"
    val catchUp: String get() = "Catch-up"
    val moveAllToToday: String get() = "Move all to today"

    /** Says only how much there is, and nothing about the days without the app. */
    fun waited(count: Int): String =
        if (count == 1) "1 task waited for you" else "$count tasks waited for you"

    val nothingTomorrow: String get() = "Nothing planned yet"
}

internal object GenZRitualWords : RitualWords {
    override fun name(ritual: Ritual): String = when (ritual) {
        Ritual.LOCK_IN -> "Lock in"
        Ritual.WRAP_UP -> "Wrap-up"
    }

    override fun lockInLine(main: Int, meetings: Int): String {
        val quests = when (main) {
            0 -> "no main quest yet"
            1 -> "1 main quest today"
            else -> "$main main quests today"
        }
        return listOfNotNull(quests, meetingsText(meetings)).joinToString() + ". lock in?"
    }

    override fun wrapUpLine(done: Int, left: Int): String {
        val wins = if (done == 1) "1 W today" else "$done W's today"
        return if (left == 0) "$wins. wrap up?" else "$wins. $left left, wrap up?"
    }

    override val lockInDone = "Let's go"
}

internal object ClassicRitualWords : RitualWords {
    override fun name(ritual: Ritual): String = when (ritual) {
        Ritual.LOCK_IN -> "Plan your day"
        Ritual.WRAP_UP -> "Review your day"
    }

    override fun lockInLine(main: Int, meetings: Int): String {
        val musts = when (main) {
            0 -> "No must do for today yet."
            1 -> "You have 1 must do today."
            else -> "You have $main musts today."
        }
        return listOfNotNull(musts, meetingsText(meetings)?.let { "$it." }).joinToString(" ")
    }

    override fun wrapUpLine(done: Int, left: Int): String = "$done done today, $left still open."

    override val lockInDone = "Start the day"
}

private fun meetingsText(count: Int): String? = when (count) {
    0 -> null
    1 -> "1 meeting"
    else -> "$count meetings"
}
