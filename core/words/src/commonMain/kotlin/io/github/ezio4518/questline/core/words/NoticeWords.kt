package io.github.ezio4518.questline.core.words

/** The headlines of notifications that follow the wording mode, like [Words]. */
interface NoticeWords {
    fun reminder(title: String): String

    fun eventSoon(title: String, minutes: Int): String

    /** What a notification about a task that needs a decision is called. */
    val finalBoss: String

    /** @param titles at least one. */
    fun finalBossLine(titles: List<String>): String
}

internal object GenZNoticeWords : NoticeWords {
    override fun reminder(title: String): String = "$title, now."

    override fun eventSoon(title: String, minutes: Int): String = "$title in $minutes"

    override val finalBoss = "Final Boss"

    override fun finalBossLine(titles: List<String>): String = if (titles.size == 1) {
        "“${titles.single()}” is the final boss. decide today."
    } else {
        "${titles.size} final bosses today. time to decide."
    }
}

internal object ClassicNoticeWords : NoticeWords {
    override fun reminder(title: String): String = title

    override fun eventSoon(title: String, minutes: Int): String = "$title in $minutes min"

    override val finalBoss = "Pushed 3 times"

    override fun finalBossLine(titles: List<String>): String = if (titles.size == 1) {
        "Decide today what happens to “${titles.single()}”."
    } else {
        "Decide today what happens to ${titles.size} tasks."
    }
}
