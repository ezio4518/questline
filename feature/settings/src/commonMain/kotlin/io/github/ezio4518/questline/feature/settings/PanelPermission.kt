package io.github.ezio4518.questline.feature.settings

/** Android asks the user on a screen of its own before a panel may lie above other apps. */
interface PanelPermission {
    val isGranted: Boolean

    fun ask()
}
