package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.RepeatRule
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.Tier
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

/**
 * What the user typed, understood.
 *
 * @property title the text without the parts that were understood. It can be empty.
 * @property tokens the parts that were understood, for the live highlight.
 */
data class QuickAdd(
    val title: String,
    val tier: Tier,
    val plannedDate: LocalDate,
    val reminderTime: LocalTime?,
    val estimateMin: Int?,
    val repeatRule: RepeatRule?,
    val tokens: List<Token>
) {
    data class Token(val range: IntRange, val kind: Kind)

    enum class Kind { DATE, TIME, TIER, REPEAT, ESTIMATE }

    companion object {
        /** The tier that [marks] ask for, such as `!` or `??`. */
        fun tierOf(marks: String): Tier = if ('!' in marks) Tier.MAIN else Tier.BONUS
    }
}

/**
 * Reads a quick-add line, such as `pay rent tmrw 9am !`.
 *
 * The first word of each kind counts. A second one, a wrong time such as `25:00` and every word it
 * doesn't know stay in the title.
 *
 * @param ignored the highlights that the user tapped away. They stay in the title too.
 */
fun parseQuickAdd(text: String, today: LocalDate, ignored: Set<IntRange> = emptySet()): QuickAdd {
    val found = mutableListOf<Match>()
    val words = Regex("\\S+").findAll(text).toList().flatMap { word ->
        val (marks, rest) = splitMarks(word.range, text)
        found += marks.filter { it.range !in ignored }
        listOfNotNull(rest)
    }

    var index = 0
    while (index < words.size) {
        val match = matchAt(words, index, today)
        // Words that don't count are skipped as a whole, or `every mon` would still give a `mon`.
        found += listOfNotNull(match)
            .filter { it.range !in ignored && found.none { old -> old.kind == it.kind } }
        index += match?.wordCount ?: 1
    }

    val repeatRule = found.firstValue<RepeatRule>()
    return QuickAdd(
        title = text.without(found.map { it.range }),
        tier = found.mapNotNull { it.value as? Tier }.minOrNull() ?: Tier.SIDE,
        plannedDate = found.firstValue<LocalDate>() ?: repeatRule?.onOrAfter(today) ?: today,
        reminderTime = found.firstValue<LocalTime>(),
        estimateMin = found.firstValue<Int>(),
        repeatRule = repeatRule,
        tokens = found.map { QuickAdd.Token(it.range, it.kind) }.sortedBy { it.range.first }
    )
}

private data class Word(
    val range: IntRange,
    val text: String,
    val hasMarkBefore: Boolean,
    val hasMarkAfter: Boolean
)

private data class Match(
    val range: IntRange,
    val kind: QuickAdd.Kind,
    val value: Any,
    val wordCount: Int = 1
)

private inline fun <reified T> List<Match>.firstValue(): T? =
    firstNotNullOfOrNull { it.value as? T }

/** Takes `!` and `?` off both ends of a word. Inside a word, as in a link, they mean nothing. */
private fun splitMarks(range: IntRange, text: String): Pair<List<Match>, Word?> {
    val isMark = { index: Int -> text[index] == '!' || text[index] == '?' }
    val first = range.firstOrNull { !isMark(it) }
        ?: return listOf(tierMatch(range, text)) to null
    val last = range.last { !isMark(it) }

    val ends = listOf(range.first until first, last + 1..range.last).filterNot { it.isEmpty() }
    val word = Word(
        range = first..last,
        text = text.substring(first..last).lowercase(),
        hasMarkBefore = first > range.first,
        hasMarkAfter = last < range.last
    )
    return ends.map { tierMatch(it, text) } to word
}

private fun tierMatch(range: IntRange, text: String): Match =
    Match(range, QuickAdd.Kind.TIER, QuickAdd.tierOf(text.substring(range)))

/** What starts at this word. Two words come first, so `every fri` isn't a date. */
private fun matchAt(words: List<Word>, index: Int, today: LocalDate): Match? {
    val word = words[index]
    val one = word.text.trimEnd(',', '.')
    // A mark between two words, as in `every! day`, keeps them apart.
    val next = words.getOrNull(index + 1)
        ?.takeIf { !word.hasMarkAfter && !it.hasMarkBefore }
    val pair = next?.let {
        val second = next.text.trimEnd(',', '.')
        val range = word.range.first..next.range.last
        repeatOf(one, second)?.let { Match(range, QuickAdd.Kind.REPEAT, it, wordCount = 2) }
            ?: timeOf(one + second).takeIf { second in HALVES }
                ?.let { Match(range, QuickAdd.Kind.TIME, it, wordCount = 2) }
    }
    return pair ?: matchOf(one, word.range, today)
}

private fun matchOf(word: String, range: IntRange, today: LocalDate): Match? =
    WEEKDAYS.takeIf { word == "weekdays" }?.let { Match(range, QuickAdd.Kind.REPEAT, it) }
        ?: dateOf(word, today)?.let { Match(range, QuickAdd.Kind.DATE, it) }
        ?: timeOf(word)?.let { Match(range, QuickAdd.Kind.TIME, it) }
        ?: estimateOf(word)?.let { Match(range, QuickAdd.Kind.ESTIMATE, it) }

private val WEEKDAYS =
    RepeatRule(DayOfWeek.entries.toSet() - setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY))

private val HALVES = setOf("am", "pm")

private val DAY_NAMES: Map<String, DayOfWeek> = DayOfWeek.entries.flatMap { day ->
    val name = day.name.lowercase()
    val short = when (day) {
        DayOfWeek.TUESDAY -> listOf("tue", "tues")
        DayOfWeek.THURSDAY -> listOf("thu", "thur", "thurs")
        else -> listOf(name.take("mon".length))
    }
    (short + name).map { it to day }
}.toMap()

private fun repeatOf(first: String, second: String): RepeatRule? = when {
    first != "every" -> null
    second == "day" -> RepeatRule(DayOfWeek.entries.toSet())
    second == "weekday" -> WEEKDAYS
    else -> DAY_NAMES[second]?.let { RepeatRule(setOf(it)) }
}

/** A weekday means the next one, so `fri` on a Friday is a week away. Today has its own word. */
private fun dateOf(word: String, today: LocalDate): LocalDate? = when (word) {
    "today", "tod" -> today
    "tomorrow", "tmrw" -> today.plus(1, DateTimeUnit.DAY)
    else -> DAY_NAMES[word]?.let { RepeatRule(setOf(it)).after(today) }
}

private val TIME = Regex("(\\d{1,2})(?::(\\d{2}))?(am|pm)?")
private const val NOON = 12
private const val LAST_HOUR = 23
private const val LAST_MINUTE = 59

/** `7am`, `7:30pm` and `19:30`. A bare `7` is only a number. */
private fun timeOf(word: String): LocalTime? {
    val (hourText, minuteText, half) = TIME.matchEntire(word)?.destructured ?: return null
    val typed = hourText.toInt()
    val minute = if (minuteText.isEmpty()) 0 else minuteText.toInt()
    val hour = when {
        half.isEmpty() -> typed.takeIf { minuteText.isNotEmpty() && it <= LAST_HOUR }
        typed !in 1..NOON -> null
        half == "am" -> typed % NOON
        else -> typed % NOON + NOON
    }
    return hour?.takeIf { minute <= LAST_MINUTE }?.let { LocalTime(it, minute) }
}

private val ESTIMATE = Regex("(\\d{1,3})([mh])")
private const val MINUTES_PER_HOUR = 60

/** `30m` and `1h`. Outside 5 minutes to 8 hours it is not an estimate, as in `500m swim`. */
private fun estimateOf(word: String): Int? {
    val (number, unit) = ESTIMATE.matchEntire(word)?.destructured ?: return null
    val minutes = number.toInt() * (if (unit == "h") MINUTES_PER_HOUR else 1)
    return minutes.takeIf { it in Task.MIN_ESTIMATE_MIN..Task.MAX_ESTIMATE_MIN }
}

private fun String.without(ranges: List<IntRange>): String =
    filterIndexed { index, _ -> ranges.none { index in it } }
        .split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")
