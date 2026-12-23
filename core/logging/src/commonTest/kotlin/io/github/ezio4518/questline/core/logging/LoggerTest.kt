package io.github.ezio4518.questline.core.logging

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class LoggerTest {
    private val entries = mutableListOf<LogEntry>()
    private val logger = object : Logger {
        override fun log(entry: LogEntry) {
            entries += entry
        }
    }

    @Test
    fun textHoldsTheMessageThenItsFieldsInOrder() {
        logger.info("Rollover", "Day rolled over") {
            put("moved", 3)
            put("tookMs", 12L)
            put("catchUp", false)
            put("level", LogLevel.INFO)
        }

        assertEquals(
            "Day rolled over moved=3 tookMs=12 catchUp=false level=INFO",
            entries.single().text
        )
    }

    @Test
    fun textIsJustTheMessageWithoutFields() {
        logger.debug("Panel", "Opened")

        assertEquals("Opened", entries.single().text)
        assertNull(entries.single().cause)
    }

    @Test
    fun eachFunctionLogsAtItsOwnLevel() {
        logger.debug("Tag", "a")
        logger.info("Tag", "b")
        logger.warn("Tag", "c")
        logger.error("Tag", "d")

        assertEquals(LogLevel.entries.toList(), entries.map { it.level })
    }

    @Test
    fun errorKeepsItsCause() {
        val cause = IllegalStateException()

        logger.error("Sync", "Pull failed", cause)

        assertSame(cause, entries.single().cause)
    }
}
