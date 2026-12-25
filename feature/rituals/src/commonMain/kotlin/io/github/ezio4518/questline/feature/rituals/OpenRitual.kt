package io.github.ezio4518.questline.feature.rituals

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import io.github.ezio4518.questline.core.model.Ritual
import kotlinx.coroutines.flow.StateFlow

private const val OPEN = "open"

/** Which ritual lies above the tabs. A notification can open one too. */
class OpenRitual(private val saved: SavedStateHandle) : ViewModel() {
    val ritual: StateFlow<Ritual?> = saved.getStateFlow(OPEN, null)

    fun show(ritual: Ritual) {
        saved[OPEN] = ritual
    }

    fun close() {
        saved[OPEN] = null
    }
}
