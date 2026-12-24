package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.RepeatRule
import io.github.ezio4518.questline.core.model.Tier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** [TODAY] is a Thursday. */
class QuickAddTest {
    private val everyDay = RepeatRule(DayOfWeek.entries.toSet())
    private val weekdays =
        RepeatRule(DayOfWeek.entries.toSet() - setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY))
    private val mondays = RepeatRule(setOf(DayOfWeek.MONDAY))

    private data class Row(
        val text: String,
        val title: String,
        val date: LocalDate = TODAY,
        val tier: Tier = Tier.SIDE,
        val time: LocalTime? = null,
        val estimate: Int? = null,
        val repeat: RepeatRule? = null
    )

    private fun check(table: List<Row>) {
        for (row in table) {
            val parsed = parseQuickAdd(row.text, TODAY)
            val actual = Row(
                text = row.text,
                title = parsed.title,
                date = parsed.plannedDate,
                tier = parsed.tier,
                time = parsed.reminderTime,
                estimate = parsed.estimateMin,
                repeat = parsed.repeatRule
            )
            assertEquals(row, actual)
        }
    }

    /** The grammar table of the product spec, section 6 F3. */
    @Test
    fun understandsTheWholeGrammar() = check(
        listOf(
            Row("gym today", "gym"),
            Row("gym tod", "gym"),
            Row("gym tmrw", "gym", day(1)),
            Row("gym tomorrow", "gym", day(1)),
            Row("gym fri", "gym", day(1)),
            Row("gym 7am", "gym", time = LocalTime(7, 0)),
            Row("gym 19:30", "gym", time = LocalTime(19, 30)),
            Row("gym !", "gym", tier = Tier.MAIN),
            Row("gym ?", "gym", tier = Tier.BONUS),
            Row("gym every day", "gym", repeat = everyDay),
            Row("gym weekdays", "gym", repeat = weekdays),
            Row("gym every mon", "gym", day(4), repeat = mondays),
            Row("gym 30m", "gym", estimate = 30),
            Row("gym 1h", "gym", estimate = 60),
            Row("gym", "gym")
        )
    )

    @Test
    fun understandsEverythingAtOnce() = check(
        listOf(
            Row(
                "pay rent tmrw 9am ! 15m",
                "pay rent",
                day(1),
                Tier.MAIN,
                LocalTime(9, 0),
                estimate = 15
            ),
            Row(
                "! Mummy ko CALL karna Tmrw 7 PM",
                "Mummy ko CALL karna",
                day(1),
                Tier.MAIN,
                LocalTime(19, 0)
            ),
            Row("tmrw, buy milk.", "buy milk.", day(1)),
            Row("gym every weekday 6:15am", "gym", time = LocalTime(6, 15), repeat = weekdays)
        )
    )

    @Test
    fun aWeekdayIsAlwaysTheNextOne() = check(
        listOf(
            Row("a sat", "a", day(2)),
            Row("a sunday", "a", day(3)),
            Row("a tues", "a", day(5)),
            Row("a wed", "a", day(6)),
            Row("a thu", "a", day(7)),
            Row("a every thu", "a", TODAY, repeat = RepeatRule(setOf(DayOfWeek.THURSDAY)))
        )
    )

    @Test
    fun readsTwelveHourTimes() = check(
        listOf(
            Row("a 12am", "a", time = LocalTime(0, 0)),
            Row("a 12pm", "a", time = LocalTime(12, 0)),
            Row("a 12:30am", "a", time = LocalTime(0, 30)),
            Row("a 11:59pm", "a", time = LocalTime(23, 59)),
            Row("a 0:05", "a", time = LocalTime(0, 5))
        )
    )

    @Test
    fun marksCountAtTheEndsOfAWord() = check(
        listOf(
            Row("!call mom", "call mom", tier = Tier.MAIN),
            Row("call mom!!", "call mom", tier = Tier.MAIN),
            Row("call mom tmrw!", "call mom", day(1), Tier.MAIN),
            Row("sort photos?", "sort photos", tier = Tier.BONUS),
            Row("! or ? wins", "or wins", tier = Tier.MAIN),
            Row("read x.com/a?b=1", "read x.com/a?b=1"),
            Row("a every! mon", "a every", day(4), Tier.MAIN),
            Row("a 9! am", "a 9 am", tier = Tier.MAIN),
            Row("a !every mon!", "a", day(4), Tier.MAIN, repeat = mondays)
        )
    )

    @Test
    fun leavesOtherWordsInTheTitle() = check(
        listOf(
            Row("kal gym jana hai", "kal gym jana hai"),
            Row("buy 7 eggs", "buy 7 eggs"),
            Row("book 25:00 13pm 9:75", "book 25:00 13pm 9:75"),
            Row("run 500m 2m 9h", "run 500m 2m 9h"),
            Row("call every client", "call every client"),
            Row("move fri call to mon", "move call to mon", day(1)),
            Row("gym every mon every fri", "gym every fri", day(4), repeat = mondays),
            Row("todayish  monkey", "todayish monkey"),
            Row("tmrw 7am", "", day(1), time = LocalTime(7, 0)),
            Row("", "")
        )
    )

    @Test
    fun highlightsWhatItUnderstood() {
        val text = "pay rent tmrw 9 am!"

        val tokens = parseQuickAdd(text, TODAY).tokens

        assertEquals(
            listOf(
                "tmrw" to QuickAdd.Kind.DATE,
                "9 am" to QuickAdd.Kind.TIME,
                "!" to QuickAdd.Kind.TIER
            ),
            tokens.map { text.substring(it.range) to it.kind }
        )
    }

    @Test
    fun highlightsNeverOverlap() {
        val words = listOf("a", "every", "!every", "every!", "mon", "mon!", "?mon", "9", "9!", "am")
        val pairs = words.flatMap { first -> words.map { second -> "$first $second" } }
        for (text in pairs.flatMap { pair -> words.map { third -> "$pair $third" } }) {
            val ranges = parseQuickAdd(text, TODAY).tokens.map { it.range }

            assertTrue(ranges.zipWithNext().all { (a, b) -> a.last < b.first }, "$text: $ranges")
        }
    }

    @Test
    fun aHighlightCanBeTappedAway() {
        val text = "buy sun cream !"
        val (sun, mark) = parseQuickAdd(text, TODAY).tokens.map { it.range }

        val withoutDate = parseQuickAdd(text, TODAY, ignored = setOf(sun))
        val withoutBoth = parseQuickAdd(text, TODAY, ignored = setOf(sun, mark))

        assertEquals("buy sun cream", withoutDate.title)
        assertEquals(TODAY, withoutDate.plannedDate)
        assertEquals(Tier.MAIN, withoutDate.tier)
        assertEquals("buy sun cream !", withoutBoth.title)
        assertEquals(Tier.SIDE, withoutBoth.tier)
    }

    @Test
    fun noPartOfATappedAwayHighlightComesBack() {
        val text = "write every mon 9 am"
        val ranges = parseQuickAdd(text, TODAY).tokens.map { it.range }

        val parsed = parseQuickAdd(text, TODAY, ignored = ranges.toSet())

        assertEquals(text, parsed.title)
        assertEquals(emptyList(), parsed.tokens)
        assertEquals(TODAY, parsed.plannedDate)
    }
}
