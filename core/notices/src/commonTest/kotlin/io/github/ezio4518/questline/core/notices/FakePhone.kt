package io.github.ezio4518.questline.core.notices

import io.github.ezio4518.questline.core.rules.Notice
import kotlin.time.Instant

internal class FakePhone :
    NoticeLogStore,
    AlarmClock,
    Notifier {
    var log = NoticeLog()
    var alarm: Instant? = null
    var kept = emptySet<String>()
    val said = mutableListOf<String>()
    val silent = mutableListOf<Boolean>()

    override suspend fun read() = log

    override suspend fun write(log: NoticeLog) {
        this.log = log
    }

    override fun wakeAt(instant: Instant) {
        alarm = instant
    }

    override fun show(card: NoticeCard, isSilent: Boolean) {
        said += "${card.title} | ${card.text}"
        silent += isSilent
    }

    override fun hide(notice: Notice) {
        kept -= notice.key
    }

    override fun keep(keys: Set<String>) {
        kept = keys - Notice.PanelStopped.key
    }
}
