package io.github.ezio4518.questline.feature.settings

import io.github.ezio4518.questline.core.data.Backup
import io.github.ezio4518.questline.core.sync.Account
import io.github.ezio4518.questline.core.sync.Backend
import io.github.ezio4518.questline.core.sync.Pull
import io.github.ezio4518.questline.core.sync.Supabase
import io.github.ezio4518.questline.core.sync.SyncEngine
import io.github.ezio4518.questline.core.sync.SyncProblem
import io.github.ezio4518.questline.core.sync.SyncRow
import io.github.ezio4518.questline.core.sync.SyncStore
import io.github.ezio4518.questline.core.testing.FakeClock
import io.github.ezio4518.questline.core.testing.FakeSyncServer
import io.github.ezio4518.questline.core.testing.InMemorySessionStore
import io.github.ezio4518.questline.core.testing.InMemoryTaskRepository
import io.github.ezio4518.questline.core.testing.RecordingLogger
import io.github.ezio4518.questline.core.testing.testQuests
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.io.IOException

private const val LOGIN =
    """{"access_token":"a","refresh_token":"r","expires_in":3600,"user":{"id":"me","email":"a@b.c"}}"""

@OptIn(ExperimentalCoroutinesApi::class)
class AccountViewModelTest {
    private object NoRows : SyncStore {
        override suspend fun begin(userId: String) = 0L

        override suspend fun apply(pull: Pull) = Unit

        override suspend fun changes(): List<SyncRow> = emptyList()

        override suspend fun pushed(rows: List<SyncRow>, revision: Long) = Unit

        override suspend fun forgetServer() = Unit
    }

    private val main = StandardTestDispatcher()
    private val sessions = InMemorySessionStore()
    private val server = FakeSyncServer()
    private var isOnline = true
    private var status = HttpStatusCode.OK
    private var erased = 0
    private val proof = GoogleLogin { GoogleAnswer.Proof("token", "nonce") }

    @BeforeTest
    fun setMain() = Dispatchers.setMain(main)

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    private fun TestScope.viewModel(): AccountViewModel {
        val engine = MockEngine.create {
            dispatcher = main
            addHandler {
                if (!isOnline) throw IOException("no network")
                respond(
                    if (status ==
                        HttpStatusCode.OK
                    ) {
                        LOGIN
                    } else {
                        """{"error_code":"no"}"""
                    },
                    status
                )
            }
        }
        val clock = FakeClock(Instant.parse("2026-12-26T08:00:00Z"))
        val supabase = Supabase(Backend("https://quest.test", ""), HttpClient(engine))
        val account = Account(supabase, sessions, clock)
        val quests = testQuests(InMemoryTaskRepository(), backgroundScope, clock)
        val scope: CoroutineScope = backgroundScope
        val sync = SyncEngine({ server }, NoRows, RecordingLogger())
        val backup = Backup(account, sync, quests, scope, clock)
        return AccountViewModel(account, backup, { erased++ }, quests, main).also { model ->
            backgroundScope.launch { model.state.collect() }
            runCurrent()
        }
    }

    private val AccountViewModel.now get() = assertNotNull(state.value)

    @Test
    fun aSignInIsFollowedByABackup() = runTest(main) {
        val model = viewModel()
        assertNull(model.now.backup.user)

        model.signIn(proof)
        runCurrent()

        assertEquals("a@b.c", model.now.backup.user?.email)
        assertNotNull(model.now.backup.syncedAt)
        assertEquals(false, model.now.isBusy)
    }

    @Test
    fun everyAnswerOfGoogleHasItsText() = runTest(main) {
        val model = viewModel()
        fun problemAfter(login: GoogleLogin): AccountProblem? {
            model.signIn(login)
            runCurrent()
            return model.now.problem
        }

        assertEquals(AccountProblem.NO_GOOGLE, problemAfter { GoogleAnswer.Unavailable })
        assertEquals(AccountProblem.SIGN_IN_FAILED, problemAfter { GoogleAnswer.Failed })
        assertNull(problemAfter { GoogleAnswer.Cancelled })
        status = HttpStatusCode.BadRequest
        assertEquals(AccountProblem.SIGN_IN_FAILED, problemAfter(proof))
        isOnline = false
        assertEquals(AccountProblem.OFFLINE, problemAfter(proof))
        assertNull(sessions.saved)
    }

    @Test
    fun aSecondTapAsksGoogleOnlyOnce() = runTest(main) {
        val model = viewModel()
        val answer = CompletableDeferred<GoogleAnswer>()
        var asked = 0
        val slow = GoogleLogin {
            asked++
            answer.await()
        }

        repeat(3) {
            model.signIn(slow)
            runCurrent()
        }
        assertEquals(true, model.now.isBusy)
        answer.complete(GoogleAnswer.Cancelled)
        runCurrent()

        assertEquals(1, asked)
        assertEquals(false, model.now.isBusy)
    }

    @Test
    fun tasksAreRemovedOnlyAfterABackup() = runTest(main) {
        val model = viewModel()
        model.signIn(proof)
        runCurrent()

        server.problem = SyncProblem.OFFLINE
        model.signOut(removeTasks = true)
        runCurrent()
        assertEquals(AccountProblem.NOT_REMOVED, model.now.problem)
        assertEquals(0, erased)
        assertNotNull(sessions.saved)

        server.problem = null
        model.signOut(removeTasks = true)
        runCurrent()
        assertEquals(1, erased)
        assertNull(sessions.saved)
    }

    @Test
    fun signingOutKeepsTheTasksWhenAsked() = runTest(main) {
        val model = viewModel()
        model.signIn(proof)
        runCurrent()
        server.problem = SyncProblem.OFFLINE

        model.signOut(removeTasks = false)
        runCurrent()

        assertEquals(0, erased)
        assertNull(model.now.backup.user)
    }

    @Test
    fun anAccountThatCouldNotBeDeletedIsStillThere() = runTest(main) {
        val model = viewModel()
        model.signIn(proof)
        runCurrent()

        isOnline = false
        model.deleteAccount()
        runCurrent()
        assertEquals(AccountProblem.NOT_DELETED, model.now.problem)
        assertNotNull(sessions.saved)

        isOnline = true
        model.deleteAccount()
        runCurrent()
        assertNull(sessions.saved)
        assertNull(model.now.problem)
    }
}
