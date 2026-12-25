package io.github.ezio4518.questline.panel

import android.content.Intent
import io.github.ezio4518.questline.core.model.TaskId

/** The way from the panel into the app, which this module knows nothing about. */
fun interface PanelLinks {
    /** @param task what to show, or null for the app as it is. */
    fun intentFor(task: TaskId?): Intent
}
