package io.github.ezio4518.questline.core.data

import io.github.ezio4518.questline.core.model.NoticeHealth
import kotlinx.coroutines.flow.StateFlow

/** Port for the screens of the phone that notifications depend on. */
interface NoticeCare {
    val health: StateFlow<NoticeHealth>

    /** Android doesn't say when the user changed something, so this is for every return to the app. */
    fun check()

    fun openNotificationSettings()

    fun openAlarmSettings()
}
