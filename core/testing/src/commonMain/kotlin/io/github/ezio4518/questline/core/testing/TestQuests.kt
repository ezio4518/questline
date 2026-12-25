package io.github.ezio4518.questline.core.testing

import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.data.TaskRepository
import io.github.ezio4518.questline.core.logging.LogEntry
import io.github.ezio4518.questline.core.logging.Logger
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.datetime.TimeZone

/** A clock that a test moves by hand. */
class FakeClock(var instant: Instant) : Clock {
    override fun now(): Instant = instant
}

class RecordingLogger : Logger {
    val entries = mutableListOf<LogEntry>()

    override fun log(entry: LogEntry) {
        entries += entry
    }
}

fun testQuests(
    repository: TaskRepository,
    scope: CoroutineScope,
    clock: Clock,
    zone: TimeZone = TimeZone.UTC,
    logger: Logger = RecordingLogger(),
    settings: SettingsRepository = InMemorySettingsRepository()
) = Quests(repository, settings, scope, logger, clock) { zone }
