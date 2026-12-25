package io.github.ezio4518.questline

import android.content.Context
import io.github.ezio4518.questline.feature.settings.PanelPermission
import io.github.ezio4518.questline.panel.askToShowPanel
import io.github.ezio4518.questline.panel.canShowPanel

internal class PanelPermissionOnPhone(private val context: Context) : PanelPermission {
    override val isGranted: Boolean get() = context.canShowPanel()

    override fun ask() = context.askToShowPanel()
}
