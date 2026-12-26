package io.github.ezio4518.questline.core.words

import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.core.model.Tier

/** The plain wording, for people who don't want the slang. */
object ClassicWords : Words {
    override fun tier(tier: Tier): String = when (tier) {
        Tier.MAIN -> "Must do"
        Tier.SIDE -> "Flexible"
        Tier.BONUS -> "If there's time"
    }

    override fun pushBadge(count: Int): String = when (count) {
        1 -> "Pushed once"
        2 -> "Pushed twice"
        else -> "Decide now"
    }

    override fun outcome(outcome: Outcome): String = when (outcome) {
        Outcome.EARLY -> "Done early"
        Outcome.ON_TIME -> "Done"
        Outcome.LATE -> "Done late"
    }

    override fun win(outcome: Outcome, count: Int): String =
        if (outcome == Outcome.ON_TIME) "Done · $count today" else outcome(outcome)

    override fun greeting(name: String?): String = if (name == null) "Today" else "Hello, $name"

    override fun mainDone(done: Int, total: Int): String =
        "$done of $total ${if (total == 1) "must" else "musts"} done"

    override fun stacked(cap: Int): String = "You have more than $cap musts today"

    override fun streak(days: Int): String = "Streak · ${daysText(days)}"

    override val rituals: RitualWords = ClassicRitualWords

    override val notices: NoticeWords = ClassicNoticeWords

    override val doneToday = "Done"
    override val cleanSweep = "All musts done"
    override val cleanSweepDetail = "Everything that mattered today is done."
    override val emptyToday = "No tasks today"
    override val emptyMain = "No musts yet"
    override val addTask = "Add a task…"
    override val newTask = "New task"
    override val vault = "Later"
    override val vaultDetail = "Tasks with no date. Swipe one right to move it to today."
    override val emptyVault = "Nothing for later. Add a task that has no date yet."
    override val letGo = "Remove it"
    override val wasLetGo = "Removed"
    override val finalBossTitle = "Pushed 3 times. Decide what to do"
    override val finalBossHint = "Choose what happens to it:"
}
