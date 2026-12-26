package io.github.ezio4518.questline.core.sync

import io.github.ezio4518.questline.core.logging.Logger
import io.github.ezio4518.questline.core.logging.error
import io.github.ezio4518.questline.core.logging.warn
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface SyncOutcome {
    /** @property received how many rows other phones changed. */
    data class Done(val received: Int, val sent: Int) : SyncOutcome

    data class Failed(val problem: SyncProblem) : SyncOutcome
}

/**
 * Pull, merge, push, and again from the start when another phone was faster.
 *
 * @param clientOf the server for one user, so that a sync never goes on in the account of another.
 */
class SyncEngine(
    private val clientOf: (userId: String) -> SyncClient,
    private val store: SyncStore,
    private val logger: Logger
) {
    private val oneAtATime = Mutex()

    // The database has no common exception type for all the ways in which saving can fail.
    @Suppress("TooGenericExceptionCaught")
    suspend fun sync(userId: String): SyncOutcome = oneAtATime.withLock {
        try {
            sync(clientOf(userId), store.begin(userId))
        } catch (e: CancellationException) {
            throw e
        } catch (e: SyncException) {
            if (e.problem !in EXPECTED) logger.error(SyncEvent.SYNC_FAILED, e)
            SyncOutcome.Failed(e.problem)
        } catch (e: Exception) {
            logger.error(SyncEvent.SYNC_FAILED, e)
            SyncOutcome.Failed(SyncProblem.OTHER)
        }
    }

    private suspend fun sync(client: SyncClient, start: Long): SyncOutcome {
        var known = start
        var received = 0
        var sent = 0
        repeat(MAX_TRIES) {
            val pull = client.pull(known)
            if (pull.rows.isNotEmpty()) {
                store.apply(pull)
                known = pull.revision
                received += pull.rows.size
            } else if (pull.revision < known) {
                logger.warn(SyncEvent.SERVER_STARTED_AGAIN)
                store.forgetServer()
                known = 0
            }
            val changes = store.changes()
            val pushed = push(client, known, changes)
            sent += pushed.sent
            known = pushed.revision
            if (pushed.sent == changes.size) return SyncOutcome.Done(received, sent)
        }
        throw SyncException(SyncProblem.OTHER)
    }

    private suspend fun push(client: SyncClient, start: Long, changes: List<SyncRow>): Pushed {
        var pushed = Pushed(start, 0)
        for (rows in changes.chunked(SyncClient.MAX_ROWS)) {
            val revision = client.push(pushed.revision, rows) ?: break
            store.pushed(rows, revision)
            pushed = Pushed(revision, pushed.sent + rows.size)
        }
        return pushed
    }

    private class Pushed(val revision: Long, val sent: Int)

    private companion object {
        const val MAX_TRIES = 5

        /** The user sees them, and nobody can repair them in the code. */
        val EXPECTED = setOf(SyncProblem.OFFLINE, SyncProblem.SIGNED_OUT)
    }
}
