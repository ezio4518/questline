package io.github.ezio4518.questline.core.testing

import io.github.ezio4518.questline.core.data.PanelCare
import io.github.ezio4518.questline.core.model.PanelHealth
import kotlinx.coroutines.flow.MutableStateFlow

class FakePanelCare(health: PanelHealth = PanelHealth()) : PanelCare {
    override val health = MutableStateFlow(health)

    override fun check() = Unit

    override fun askToShow() = Unit

    override fun openBatterySettings() = Unit
}
