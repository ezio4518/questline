package io.github.ezio4518.questline.panel

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.Trace
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelStoreOwner
import io.github.ezio4518.questline.core.model.HandleSettings
import io.github.ezio4518.questline.core.model.PanelSettings
import io.github.ezio4518.questline.core.model.PanelSide
import io.github.ezio4518.questline.feature.panel.PanelState
import io.github.ezio4518.questline.feature.panel.panelWidth

private const val FIRST_FRAME = "panel_first_frame"

/**
 * The two windows above all apps: the handle, which is always there, and the panel.
 *
 * The panel is built once and then only hidden. To add its window at the first touch would take
 * longer than the finger does.
 */
internal class PanelWindows(
    private val context: Context,
    onOpen: () -> Unit,
    private val onHide: () -> Unit
) {
    private val manager = context.getSystemService(WindowManager::class.java)
    private val owner = PanelOwner()

    val state = PanelState(::setShown, onOpen)
    val viewModelStoreOwner: ViewModelStoreOwner get() = owner

    private val root = PanelRoot(context).apply { visibility = View.GONE }
    private val handle = HandleView(context, state, ::widthOfPanel) {
        // Android is still handing out the insets that this change comes from.
        root.post(::placeHandle)
    }
    private var place = HandleSettings()
    private val touch = TouchWatch(context, ::placeHandle)
    private var isAdded = false
    private var blur = 0

    fun show(onBack: () -> Unit, content: @Composable () -> Unit) {
        root.onBack = onBack
        owner.start(root)
        root.addView(
            ComposeView(context).apply {
                setContent {
                    BlurWith(state, ::blur)
                    content()
                }
            }
        )
        manager.addView(handle, handleParams())
        manager.addView(root, panelParams())
        isAdded = true
        touch.start()
    }

    private fun blur(radius: Int) {
        blur = radius
        if (isAdded) manager.updateViewLayout(root, panelParams())
    }

    fun showHandle(settings: PanelSettings, accent: Int) {
        place = settings.handle
        handle.show(settings, accent)
        placeHandle()
    }

    private fun placeHandle() {
        if (isAdded) manager.updateViewLayout(handle, handleParams())
    }

    fun remove() {
        isAdded = false
        touch.stop()
        manager.removeView(root)
        manager.removeView(handle)
        owner.stop()
    }

    private fun setShown(isShown: Boolean) {
        if (isShown == root.isVisible) return
        root.isVisible = isShown
        if (isShown) root.traceFirstFrame() else onHide()
    }

    /** The time that the speed test in `benchmark` reads. */
    private fun View.traceFirstFrame() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        Trace.beginAsyncSection(FIRST_FRAME, 0)
        viewTreeObserver.registerFrameCommitCallback { Trace.endAsyncSection(FIRST_FRAME, 0) }
    }

    private fun widthOfPanel(): Float {
        val metrics = context.resources.displayMetrics
        return panelWidth((metrics.widthPixels / metrics.density).dp).value * metrics.density
    }

    @SuppressLint("RtlHardcoded") // The side is one of the phone, in every language.
    private fun handleParams() = overlay(LayoutParams.FLAG_NOT_FOCUSABLE).apply {
        val metrics = context.resources.displayMetrics
        width = (touchWidth(place.touchWidth, touch.isOn) * metrics.density).toInt()
        height = (place.length * metrics.density).toInt()
        gravity = Gravity.TOP or if (place.side == PanelSide.LEFT) Gravity.LEFT else Gravity.RIGHT
        y = handleTop(metrics.heightPixels, height, place.position)
        // On a window without focus, this flag puts the keyboard above it. See KeyboardWatch.
        if (handle.needsKeyboardInsets) {
            this.flags = this.flags or LayoutParams.FLAG_ALT_FOCUSABLE_IM
        }
        if (handle.isHidden) {
            alpha = 0f
            this.flags = this.flags or LayoutParams.FLAG_NOT_TOUCHABLE
        }
    }

    @Suppress("DEPRECATION") // The new way, setDecorFitsSystemWindows, needs an activity.
    private fun panelParams() = overlay().apply {
        width = LayoutParams.MATCH_PARENT
        height = LayoutParams.MATCH_PARENT
        // Before Android 11 the window has to shrink before the panel can tell where the keyboard is.
        softInputMode = LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        // The panel also goes below the bars of the system and keeps clear of them itself.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            fitInsetsTypes = 0
            layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) blurBelow(blur, manager)
    }

    private fun overlay(flags: Int = 0) = LayoutParams(
        LayoutParams.TYPE_APPLICATION_OVERLAY,
        flags or LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    )
}
