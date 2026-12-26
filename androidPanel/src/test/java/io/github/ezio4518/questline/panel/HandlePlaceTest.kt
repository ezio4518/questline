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
    fun withTalkBackTheHandleIsAsWideAsItGets() {
        assertEquals(20, touchWidth(setting = 20, isFoundByTouch = false))
        assertEquals(32, touchWidth(setting = 20, isFoundByTouch = true))
    }

    @Test
    fun aHandleThatIsTooLongStartsAtTheTop() {
        assertEquals(45, handleTop(screen = 300, length = 400, position = 85))
    }
}
