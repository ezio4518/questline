package io.github.ezio4518.questline.core.logging

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class LoggerTest {
    private enum class Event { DAY_ROLLED_OVER, PANEL_OPENED, PULL_FAILED }

    private enum class Field { MOVED, TOOK_MS, CATCH_UP, LEVEL }

    private val entries = mutableListOf<LogEntry>()
    private val logger = object : Logger {
        override fun log(entry: LogEntry) {
            entries += entry
        }
    }

    @Test
    fun textHoldsTheEventThenItsFieldsInOrder() {
        logger.info(Event.DAY_ROLLED_OVER) {
            put(Field.MOVED, 3)
            put(Field.TOOK_MS, 12L)
            put(Field.CATCH_UP, false)
            put(Field.LEVEL, LogLevel.INFO)
        }

        assertEquals(
            "DAY_ROLLED_OVER MOVED=3 TOOK_MS=12 CATCH_UP=false LEVEL=INFO",
            entries.single().text
        )
    }

    @Test
    fun textIsJustTheEventWithoutFields() {
        logger.debug(Event.PANEL_OPENED)

        assertEquals("PANEL_OPENED", entries.single().text)
        assertNull(entries.single().cause)
    }

    @Test
    fun eachFunctionLogsAtItsOwnLevel() {
        logger.debug(Event.PANEL_OPENED)
        logger.info(Event.PANEL_OPENED)
        logger.warn(Event.PANEL_OPENED)
        logger.error(Event.PANEL_OPENED)

        assertEquals(LogLevel.entries.toList(), entries.map { it.level })
    }

    @Test
    fun errorKeepsItsCause() {
        val cause = IllegalStateException()

        logger.error(Event.PULL_FAILED, cause)

        assertSame(cause, entries.single().cause)
    }
}
