package io.github.ezio4518.questline.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class PanelHealthTest {
    private val on = PanelSettings(isOn = true)

    @Test
    fun aPanelThatIsOffHasNoProblem() {
        val health = PanelHealth(isAllowed = false, wasStopped = true)
        assertEquals(null, health.problem(PanelSettings(isOn = false)))
        assertEquals(PanelProblem.NOT_ALLOWED, health.problem(on))
        assertEquals(PanelProblem.STOPPED, health.copy(isAllowed = true).problem(on))
        assertEquals(null, PanelHealth().problem(on))
    }

    @Test
    fun theBrandIsKnownByItsMaker() {
        assertEquals(PhoneBrand.XIAOMI, PhoneBrand.of("Redmi"))
        assertEquals(PhoneBrand.OPPO, PhoneBrand.of("OnePlus"))
        assertEquals(PhoneBrand.OTHER, PhoneBrand.of("Google"))
    }
}
