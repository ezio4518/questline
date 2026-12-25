package io.github.ezio4518.questline.core.testing

import io.github.ezio4518.questline.core.data.NoticeCare
import io.github.ezio4518.questline.core.model.NoticeHealth
import kotlinx.coroutines.flow.MutableStateFlow

class FakeNoticeCare(health: NoticeHealth = NoticeHealth()) : NoticeCare {
    override val health = MutableStateFlow(health)

    override fun check() = Unit

    override fun openNotificationSettings() = Unit

    override fun openAlarmSettings() = Unit
}
