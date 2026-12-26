package io.github.ezio4518.questline.core.notices

import io.github.ezio4518.questline.core.analytics.AnalyticsTracker
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.CalendarSnapshot
import io.github.ezio4518.questline.core.model.NoticeKind
import io.github.ezio4518.questline.core.testing.InMemorySettingsRepository
import io.github.ezio4518.questline.core.testing.RecordingLogger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

internal fun testEngine(
    quests: Quests,
    settings: SettingsRepository,
    phone: FakePhone,
    calendar: Flow<CalendarSnapshot> = flowOf(CalendarSnapshot.Off),
    onEvent: (String) -> Unit = {}
): NoticeEngine {
    val analytics = AnalyticsTracker(quests, settings) { onEvent(it.toString()) }
    val reports = NoticeReports(RecordingLogger(), analytics)
    return NoticeEngine(quests, settings, calendar, phone, PhoneOutlets(phone, phone), reports)
}

/** For the tests that are about reminders alone. */
internal fun onlyReminders() = InMemorySettingsRepository(
    AppSettings(mutedNotices = NoticeKind.entries.toSet() - NoticeKind.REMINDER)
)
