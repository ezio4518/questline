package io.github.ezio4518.questline.core.data

import io.github.ezio4518.questline.core.model.PanelHealth
import kotlinx.coroutines.flow.StateFlow

/** Port for the screens of the phone that the edge panel depends on. */
interface PanelCare {
    val health: StateFlow<PanelHealth>

    /** Android doesn't say when the user changed something, so this is for every return to the app. */
    fun check()

    fun askToShow()

    fun openBatterySettings()
}
