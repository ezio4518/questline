package io.github.ezio4518.questline.panel

import android.app.AppOpsManager
import android.content.Context

/** Calls [onGone] when the user takes away "Display over other apps". */
internal class PermissionWatch(private val context: Context, private val onGone: () -> Unit) {
    private val manager = context.getSystemService(AppOpsManager::class.java)
    private val listener = AppOpsManager.OnOpChangedListener { _, _ ->
        if (!context.canShowPanel()) onGone()
    }

    fun start() = manager.startWatchingMode(
        AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW,
        context.packageName,
        listener
    )

    fun stop() = manager.stopWatchingMode(listener)
}
