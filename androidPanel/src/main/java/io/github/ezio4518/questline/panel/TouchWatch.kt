package io.github.ezio4518.questline.panel

import android.content.Context
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityManager.TouchExplorationStateChangeListener

/** Whether the user finds things by touch, as with TalkBack. It calls [onChange] on every switch. */
internal class TouchWatch(context: Context, private val onChange: () -> Unit) {
    private val manager = context.getSystemService(AccessibilityManager::class.java)
    private val listener = TouchExplorationStateChangeListener { onChange() }

    val isOn: Boolean get() = manager.isTouchExplorationEnabled

    fun start() {
        manager.addTouchExplorationStateChangeListener(listener)
    }

    fun stop() {
        manager.removeTouchExplorationStateChangeListener(listener)
    }
}
