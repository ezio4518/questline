package io.github.ezio4518.questline.panel

import android.content.Intent
import io.github.ezio4518.questline.core.model.EventLink
import io.github.ezio4518.questline.core.model.TaskId

/** The ways out of the panel into apps that this module knows nothing about. */
interface PanelLinks {
    /** @param task what to show, or null for the app as it is. */
    fun intentFor(task: TaskId?): Intent

    fun open(event: EventLink)
}
