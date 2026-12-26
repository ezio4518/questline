package io.github.ezio4518.questline.core.data

import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.sync.Account
import io.github.ezio4518.questline.core.sync.SyncEngine
import io.github.ezio4518.questline.core.sync.SyncOutcome
import io.github.ezio4518.questline.core.sync.SyncProblem
import io.github.ezio4518.questline.core.sync.User
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull

/** A user who opens the app offline must not wait for long. */
private val LONGEST_WAIT = 3.seconds

/** @property syncedAt the last time that everything on this phone was also on the server. */
data class BackupState(
    val user: User? = null,
    val isRunning: Boolean = false,
    val syncedAt: Instant? = null,
    val problem: SyncProblem? = null
)

/**
 * Keeps the server and this phone the same while somebody is signed in.
 *
 * @param scope lives as long as the app, so a sync ends properly when nobody waits for it any more.
 */
class Backup(
    private val account: Account,
    private val engine: SyncEngine,
    private val quests: Quests,
    private val scope: CoroutineScope,
    private val clock: Clock = Clock.System
) {
    private class Progress(val running: Int = 0, val problem: SyncProblem? = null)

    private val progress = MutableStateFlow(Progress())

    val isOn: Flow<Boolean> =
        account.session.map { it != null && !it.isOver }.distinctUntilChanged()

    val state: Flow<BackupState> = combine(account.session, progress) { session, progress ->
        if (session == null) {
            BackupState()
        } else {
            BackupState(
                user = User(session.userId, session.email),
                isRunning = progress.running > 0,
                syncedAt = session.syncedAt,
                problem = if (session.isOver) SyncProblem.SIGNED_OUT else progress.problem
            )
        }
    }.distinctUntilChanged()

    /** @return null when nobody is signed in. */
    suspend fun sync(): SyncOutcome? = scope.async { run() }.await()

    /**
     * To be called before the day is opened, so that this phone doesn't roll over a task that was
     * done on another one.
     */
    suspend fun syncBeforeTheDay() {
        withTimeoutOrNull(LONGEST_WAIT) { sync() }
    }

    private suspend fun run(): SyncOutcome? {
        val userId = account.session.first()?.userId ?: return null
        progress.update { Progress(it.running + 1, it.problem) }
        var outcome: SyncOutcome? = null
        try {
            outcome = engine.sync(userId)
        } finally {
            val problem = (outcome as? SyncOutcome.Failed)?.problem
            progress.update { Progress(it.running - 1, problem) }
        }
        if (outcome is SyncOutcome.Done) {
            account.synced(userId, clock.now())
            // What came in can be from before today.
            if (outcome.received > 0) quests.send(Command.StartDay, Surface.SYNC)
        }
        return outcome
    }
}
