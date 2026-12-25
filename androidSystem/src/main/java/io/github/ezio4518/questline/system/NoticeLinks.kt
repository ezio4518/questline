package io.github.ezio4518.questline.system

import android.content.Intent
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.rules.Notice

/** The way from a notification into the app, which this module knows nothing about. */
interface NoticeLinks {
    fun to(notice: Notice): Intent

    /** Pushes the task, and asks what has to be asked. */
    fun toPush(id: TaskId): Intent
}
