package io.github.ezio4518.questline.core.data

import io.github.ezio4518.questline.core.sync.SyncStore
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine

/** Several quick changes go to the server together. */
private val PAUSE = 5.seconds

/** Notices what the user changed on this phone and the server doesn't have yet. */
class OwnChanges(
    private val tasks: TaskRepository,
    private val settings: SettingsRepository,
    private val store: SyncStore,
    private val backup: Backup
) {
    /** Calls [onChange] for as long as the caller waits. */
    suspend fun follow(onChange: suspend () -> Unit) =
        combine(tasks.state, settings.settings, backup.isOn) { _, _, isOn -> isOn }
            .collectLatest { isOn ->
                if (!isOn) return@collectLatest
                delay(PAUSE)
                if (store.changes().isNotEmpty()) onChange()
            }
}
