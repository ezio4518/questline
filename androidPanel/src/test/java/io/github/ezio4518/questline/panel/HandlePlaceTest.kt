package io.github.ezio4518.questline.panel

import org.junit.Assert.assertEquals
import org.junit.Test

class HandlePlaceTest {
    @Test
    fun theWholeHandleStaysClearOfTheSystemGestures() {
        assertEquals(150, handleTop(screen = 1000, length = 200, position = 15))
        assertEquals(850 - 200, handleTop(screen = 1000, length = 200, position = 85))
    }

    @Test
    fun aHandleThatIsTooLongStartsAtTheTop() {
        assertEquals(45, handleTop(screen = 300, length = 400, position = 85))
    }
}
