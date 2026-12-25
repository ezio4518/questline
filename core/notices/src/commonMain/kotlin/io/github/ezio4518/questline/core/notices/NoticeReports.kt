package io.github.ezio4518.questline.core.notices

import io.github.ezio4518.questline.core.analytics.AnalyticsTracker
import io.github.ezio4518.questline.core.logging.Logger
import io.github.ezio4518.questline.core.logging.info
import io.github.ezio4518.questline.core.rules.Notice
import kotlin.time.Duration

private enum class Event { NOTICES_DUE, DAY_OPENED }

private enum class Field { COUNT, LATE_S }

/** What the [NoticeEngine] did, for the log and for the counters. */
class NoticeReports(private val logger: Logger, private val analytics: AnalyticsTracker) {
    internal fun due(count: Int, late: Duration) = logger.info(Event.NOTICES_DUE) {
        put(Field.COUNT, count)
        put(Field.LATE_S, late.inWholeSeconds)
    }

    internal fun dayOpened(late: Duration) = logger.info(Event.DAY_OPENED) {
        put(Field.LATE_S, late.inWholeSeconds)
    }

    internal suspend fun said(sent: List<Notice>, capped: List<Notice>) {
        for (notice in sent) analytics.noticeSent(notice.kind)
        for (notice in capped) analytics.noticeCapped(notice.kind)
    }
}
