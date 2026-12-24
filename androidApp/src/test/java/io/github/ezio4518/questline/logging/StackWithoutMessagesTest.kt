package io.github.ezio4518.questline.logging

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StackWithoutMessagesTest {
    @Test
    fun keepsTheTypesAndTheStackButNoMessage() {
        val inner = IllegalArgumentException("bad row: Submit visa form")
        val outer = IllegalStateException("can't save Submit visa form", inner)

        val stack = outer.stackWithoutMessages()

        assertTrue(stack.startsWith("java.lang.IllegalStateException\n"))
        assertTrue(stack.contains("Caused by: java.lang.IllegalArgumentException\n"))
        assertTrue(stack.contains("StackWithoutMessagesTest"))
        assertFalse(stack.contains("visa"))
    }
}
