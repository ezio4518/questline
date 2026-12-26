package io.github.ezio4518.questline.core.words

import io.github.ezio4518.questline.core.model.CalendarProblem
import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.core.model.Ritual
import io.github.ezio4518.questline.core.model.Tier
import kotlin.test.Test
import kotlin.test.assertEquals

/** The rows of the copy deck in the product spec, section 8, that the app shows so far. */
class CopyDeckTest {
    private class Row(val genZ: String, val classic: String, val read: Words.() -> String)

    private val deck = mapOf(
        "tier.main" to Row("Main Quest", "Must do") { tier(Tier.MAIN) },
        "tier.side" to Row("Side Quest", "Flexible") { tier(Tier.SIDE) },
        "tier.bonus" to Row("Bonus Quest", "If there's time") { tier(Tier.BONUS) },
        "push.1" to Row("Snoozed 😴", "Pushed once") { pushBadge(1) },
        "push.2" to Row("Ghosting it 👀", "Pushed twice") { pushBadge(2) },
        "push.3" to Row("Final Boss ⚔️", "Decide now") { pushBadge(3) },
        "done.early" to Row("Ate that 🔥", "Done early") { outcome(Outcome.EARLY) },
        "done.ontime" to Row("W", "Done") { outcome(Outcome.ON_TIME) },
        "done.late" to Row("Late but it counts", "Done late") { outcome(Outcome.LATE) },
        "day.clear" to Row("Clean sweep", "All musts done") { cleanSweep },
        "warn.stacked" to
            Row("Main Quest is stacked. Cut one?", "You have more than 5 musts today") {
                stacked(cap = 5)
            },
        "empty.today" to
            Row("Nothing planned. What's the main quest?", "No tasks today") { emptyToday },
        "ritual.am" to Row("Lock in", "Plan your day") { rituals.name(Ritual.LOCK_IN) },
        "ritual.pm" to Row("Wrap-up", "Review your day") { rituals.name(Ritual.WRAP_UP) },
        "cal.expired" to
            Row("Calendar needs reconnecting", "Calendar needs reconnecting") {
                CalendarTexts.problem(CalendarProblem.NOT_ALLOWED)
            }
    )

    @Test
    fun bothModesSayWhatTheDeckSays() {
        for ((key, row) in deck) {
            assertEquals(row.genZ, row.read(GenZWords), key)
            assertEquals(row.classic, row.read(ClassicWords), key)
        }
    }

    @Test
    fun oneIsNotAPlural() {
        assertEquals("0 of 1 main quest done", GenZWords.mainDone(done = 0, total = 1))
        assertEquals("1 of 4 musts done", ClassicWords.mainDone(done = 1, total = 4))
        assertEquals("Pushed once", GenZWords.pushedTimes(1))
        assertEquals("Pushed 3 times", GenZWords.pushedTimes(3))
    }

    @Test
    fun theStackedTextNamesTheUsersOwnCap() {
        assertEquals("You have more than 3 musts today", ClassicWords.stacked(cap = 3))
    }

    @Test
    fun everyWinOfTheDaySoundsDifferent() {
        val genZ = (1..4).map { GenZWords.win(Outcome.ON_TIME, it) }
        val expected =
            listOf("First W of the day ✨", "Back to back W's 💪", "Hat-trick 🎩", "4 W's today 🏆")
        assertEquals(expected, genZ)
        assertEquals("Done · 2 today", ClassicWords.win(Outcome.ON_TIME, count = 2))
        assertEquals("Ate that 🔥", GenZWords.win(Outcome.EARLY, count = 1))
    }
}
