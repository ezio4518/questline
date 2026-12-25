package io.github.ezio4518.questline.feature.panel

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.ezio4518.questline.feature.components.QuickAddInput

private const val MOVE_MS = 250

/**
 * How far the panel is on the screen. It follows the finger, and goes the rest of the way by
 * itself.
 *
 * @param onOpen the finger let go and the panel stays.
 * @param onShownChange false once the panel is out of sight, so its window can go away.
 */
@Stable
class PanelState(private val onShownChange: (Boolean) -> Unit, private val onOpen: () -> Unit) {
    /** From 0 for closed to 1 for open. */
    var openness by mutableFloatStateOf(0f)
        private set

    /** Null while the finger decides. */
    internal var goal by mutableStateOf<Goal?>(null)
        private set

    /** Null while nobody adds a task. It is kept when the panel closes, so no typing is lost. */
    var draft by mutableStateOf<QuickAddInput?>(null)

    val isOpen: Boolean get() = goal?.openness == 1f

    fun pull(openness: Float) {
        onShownChange(true)
        goal = null
        this.openness = openness.coerceIn(0f, 1f)
    }

    fun open() {
        onShownChange(true)
        goal = Goal(1f)
        onOpen()
    }

    fun close() {
        if (draft?.text.isNullOrBlank()) draft = null
        goal = Goal(0f)
    }

    internal suspend fun moveTo(goal: Goal) {
        animate(openness, goal.openness, animationSpec = tween(MOVE_MS)) { value, _ ->
            openness = value
        }
        if (goal.openness == 0f) onShownChange(false)
    }

    /** Not a data class: a second one with the same number starts a move of its own. */
    internal class Goal(val openness: Float)
}
