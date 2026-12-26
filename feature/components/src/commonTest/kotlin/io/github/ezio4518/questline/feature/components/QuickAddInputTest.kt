package io.github.ezio4518.questline.feature.components

import androidx.compose.runtime.saveable.SaverScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class QuickAddInputTest {
    private val today = LocalDate(2026, 12, 24)

    private fun QuickAddInput.title() = read(today).title

    /** `call mom fri`, after a tap on the highlighted `fri`. */
    private val friInTitle = QuickAddInput("call mom fri").let {
        it.without(it.read(today).tokens.single())
    }

    @Test
    fun aTappedWordStaysInTheTitle() {
        assertEquals("call mom", QuickAddInput("call mom fri").title())
        assertEquals("call mom fri", friInTitle.title())
        assertEquals(today, friInTitle.read(today).plannedDate)
    }

    @Test
    fun itMovesWithTheTextAroundIt() {
        assertEquals("please call mom fri", friInTitle.edited("please call mom fri").title())
        assertEquals("call mom fri", friInTitle.edited("call mom fri 9am").title())
        assertEquals("mom fri", friInTitle.edited("mom fri").title())
    }

    @Test
    fun itCountsAgainOnceItChanges() {
        assertEquals("call mom", friInTitle.edited("call mom sat").title())
        val deleted = friInTitle.edited("call mom ")
        assertEquals("call mom", deleted.edited("call mom sat").title())
    }

    @Test
    fun itSurvivesTurningThePhone() {
        val saved = with(QuickAddInput.Saver) { SaverScope { true }.save(friInTitle) }
        assertEquals(friInTitle, QuickAddInput.Saver.restore(saved!!))
    }

    @Test
    fun aPlainTextKeepsAllOfItsWords() {
        val text = "Wow! Sale tomorrow 9am or 10am, every mon fri?"
        val plain = QuickAddInput.plain(text, today)
        assertEquals(text, plain.title())
        assertEquals(text, plain.edited("$text sun").title())
        assertEquals(LocalDate(2026, 12, 27), plain.edited("$text sun").read(today).plannedDate)
    }

    @Test
    fun onlyATitleThatFitsCanBeAdded() {
        assertFalse(QuickAddInput("tmrw 9am !").read(today).canBeAdded)
        assertTrue(QuickAddInput("a".repeat(140) + " tmrw").read(today).canBeAdded)
        assertFalse(QuickAddInput("a".repeat(141)).read(today).canBeAdded)
    }
}
