package io.github.ezio4518.questline.panel

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** Android calls it "Display over other apps". Only the user can give it, on a system screen. */
fun Context.canShowPanel(): Boolean = Settings.canDrawOverlays(this)

fun Context.askToShowPanel() {
    val screen = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.fromParts("package", packageName, null)
    )
    startActivity(screen.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
