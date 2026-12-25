package io.github.ezio4518.questline.panel

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.view.KeyEvent
import android.widget.FrameLayout
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher

/** The outermost view of the panel's window. Only here can a service hear of Back. */
@SuppressLint("ViewConstructor")
internal class PanelRoot(context: Context) : FrameLayout(context) {
    var onBack: () -> Unit = {}

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            findOnBackInvokedDispatcher()?.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                OnBackInvokedCallback { onBack() }
            )
        }
    }

    // Before Android 13, Back is a key.
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val isBack = event.keyCode == KeyEvent.KEYCODE_BACK
        if (isBack && event.action == KeyEvent.ACTION_UP) onBack()
        return isBack || super.dispatchKeyEvent(event)
    }
}
