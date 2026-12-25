package io.github.ezio4518.questline.panel

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStoreOwner
import io.github.ezio4518.questline.feature.panel.PanelState
import io.github.ezio4518.questline.feature.panel.panelWidth

private const val FROM_THE_TOP = 0.4f

/**
 * The two windows above all apps: the handle, which is always there, and the panel.
 *
 * The panel is built once and then only hidden. To add its window at the first touch would take
 * longer than the finger does.
 */
internal class PanelWindows(private val context: Context) {
    private val manager = context.getSystemService(WindowManager::class.java)
    private val owner = PanelOwner()

    val state = PanelState(::setShown)
    val viewModelStoreOwner: ViewModelStoreOwner get() = owner

    private val root = PanelRoot(context).apply { visibility = View.GONE }
    private val handle = HandleView(context, state, ::widthOfPanel)

    fun show(onBack: () -> Unit, content: @Composable () -> Unit) {
        root.onBack = onBack
        owner.start(root)
        root.addView(ComposeView(context).apply { setContent(content) })
        manager.addView(handle, handleParams())
        manager.addView(root, panelParams())
    }

    fun setHandleColor(color: Int) = handle.setColor(color)

    /** After a turn of the phone, the same part of the height is another number. */
    fun placeHandle() = manager.updateViewLayout(handle, handleParams())

    fun remove() {
        manager.removeView(root)
        manager.removeView(handle)
        owner.stop()
    }

    private fun setShown(isShown: Boolean) {
        root.visibility = if (isShown) View.VISIBLE else View.GONE
    }

    private fun widthOfPanel(): Float {
        val metrics = context.resources.displayMetrics
        return panelWidth((metrics.widthPixels / metrics.density).dp).value * metrics.density
    }

    private fun handleParams() = overlay(LayoutParams.FLAG_NOT_FOCUSABLE).apply {
        val metrics = context.resources.displayMetrics
        width = (HANDLE_WIDTH_DP * metrics.density).toInt()
        height = (HANDLE_LENGTH_DP * metrics.density).toInt()
        gravity = Gravity.TOP or Gravity.END
        y = (metrics.heightPixels * FROM_THE_TOP).toInt()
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
    }

    private fun overlay(flags: Int = 0) = LayoutParams(
        LayoutParams.TYPE_APPLICATION_OVERLAY,
        flags or LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    )
}
