package io.github.ezio4518.questline.panel

import android.os.Build
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import androidx.annotation.RequiresApi

private const val CHECK_MS = 300L

/**
 * Knows whether the user types, without being in the way of it.
 *
 * Android tells a window without focus about the keyboard only when the keyboard lies above it.
 * Then the keyboard also lies above the popups of the app that the user types in, and hides them.
 * So [needsInsets] ends as soon as the keyboard is seen, and from then on this looks by itself.
 */
internal class KeyboardWatch(
    private val view: View,
    private val manager: WindowManager,
    private val onChange: () -> Unit
) {
    private var isSeen = false
    private val look = Runnable { look() }

    var isOpen = false
        private set

    val needsInsets: Boolean get() = !isSeen

    @RequiresApi(Build.VERSION_CODES.R)
    fun onInsets(insets: WindowInsets) {
        // Without the insets of the keyboard, they always say that it is closed.
        if (isSeen) return
        val isVisible = insets.isVisible(WindowInsets.Type.ime())
        if (isVisible == isOpen) return
        isOpen = isVisible
        if (isVisible) look() else stop()
    }

    fun stop() {
        view.removeCallbacks(look)
        isSeen = false
        isOpen = false
    }

    /** On a phone where the screen says nothing about the keyboard, the insets stay in charge. */
    private fun look() {
        val isVisible = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            manager.currentWindowMetrics.windowInsets.isVisible(WindowInsets.Type.ime())
        if (isSeen && !isVisible) {
            stop()
            onChange()
            return
        }
        if (isVisible && !isSeen) {
            isSeen = true
            onChange()
        }
        view.postDelayed(look, CHECK_MS)
    }
}
