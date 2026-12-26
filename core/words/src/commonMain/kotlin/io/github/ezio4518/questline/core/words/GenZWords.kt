package io.github.ezio4518.questline.core.words

import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.core.model.Tier

private const val HAT_TRICK = 3

/** The default wording. The texts come from the copy deck in the product spec, section 8. */
object GenZWords : Words {
    override fun tier(tier: Tier): String = when (tier) {
        Tier.MAIN -> "Main Quest"
        Tier.SIDE -> "Side Quest"
        Tier.BONUS -> "Bonus Quest"
    }

    override fun pushBadge(count: Int): String = when (count) {
        1 -> "Snoozed 😴"
        2 -> "Ghosting it 👀"
        else -> "Final Boss ⚔️"
    }

    override fun outcome(outcome: Outcome): String = when (outcome) {
        Outcome.EARLY -> "Ate that 🔥"
        Outcome.ON_TIME -> "W"
        Outcome.LATE -> "Late but it counts"
    }

    override fun win(outcome: Outcome, count: Int): String = when {
        outcome != Outcome.ON_TIME -> outcome(outcome)
        count == 1 -> "First W of the day ✨"
        count == 2 -> "Back to back W's 💪"
        count == HAT_TRICK -> "Hat-trick 🎩"
        else -> "$count W's today 🏆"
    }

    override fun greeting(name: String?): String = if (name == null) "lock in" else "lock in, $name"

    override fun mainDone(done: Int, total: Int): String =
        "$done of $total main ${if (total == 1) "quest" else "quests"} done"

    override fun stacked(cap: Int): String = "Main Quest is stacked. Cut one?"

    override fun streak(days: Int): String = "On a heater · ${daysText(days)}"

    override val rituals: RitualWords = GenZRitualWords

    override val notices: NoticeWords = GenZNoticeWords

    override val doneToday = "W's today"
    override val cleanSweep = "Clean sweep"
    override val cleanSweepDetail = "Every main quest, cleared."
    override val emptyToday = "Nothing planned. What's the main quest?"
    override val emptyMain = "No main quest yet"
    override val addTask = "Add a quest…"
    override val newTask = "New quest"
    override val vault = "The Vault"
    override val vaultDetail = "Captured, not planned. Swipe one out when it's time."
    override val emptyVault = "The Vault is empty. Park a someday idea here."
    override val letGo = "Let it go"
    override val wasLetGo = "Let it go"
    override val finalBossTitle = "Final Boss: this one's been dodged 3 times"
    override val finalBossHint = "No more dodging. Pick one:"
}
