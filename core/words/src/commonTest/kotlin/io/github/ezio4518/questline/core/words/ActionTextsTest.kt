package io.github.ezio4518.questline.core.words

import io.github.ezio4518.questline.core.rules.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class ActionTextsTest {
    private val today = LocalDate(2026, 12, 24)

    @Test
    fun aDayInsideASentence() {
        assertEquals("Moved to today", movedTo(today, today))
        assertEquals("Moved to tomorrow", movedTo(LocalDate(2026, 12, 25), today))
        assertEquals("Added to Mon 28 Dec", addedTo(LocalDate(2026, 12, 28), today))
    }

    @Test
    fun sinceWhenATaskIsPushed() {
        val words = ClassicWords
        assertEquals(
            "Pushed 3 times since Fri",
            words.pushedSince(3, LocalDate(2026, 12, 18), today)
        )
        assertEquals(
            "Pushed 3 times since 17 Dec",
            words.pushedSince(3, LocalDate(2026, 12, 17), today)
        )
        assertEquals("Pushed 3 times", words.pushedSince(3, null, today))
    }

    @Test
    fun theHeadingOfADay() {
        assertEquals("Tomorrow", LocalDate(2026, 12, 25).dayNameSeenFrom(today))
        assertEquals("Saturday", LocalDate(2026, 12, 26).dayNameSeenFrom(today))
        assertEquals("26 Dec", LocalDate(2026, 12, 26).shortText())
    }

    @Test
    fun everyRefusalSaysWhy() {
        val texts = Refusal.entries.map { GenZWords.refusal(it) }

        assertTrue(texts.none { it.isBlank() })
        assertEquals(
            "An estimate is 5 minutes to 8h",
            GenZWords.refusal(Refusal.ESTIMATE_OUT_OF_RANGE)
        )
    }
}
