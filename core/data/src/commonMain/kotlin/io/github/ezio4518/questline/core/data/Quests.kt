package io.github.ezio4518.questline.core.data

import io.github.ezio4518.questline.core.logging.Logger
import io.github.ezio4518.questline.core.logging.error
import io.github.ezio4518.questline.core.model.PushEvent
import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.Now
import io.github.ezio4518.questline.core.rules.RuleContext
import io.github.ezio4518.questline.core.rules.State
import io.github.ezio4518.questline.core.rules.undo
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.uuid.Uuid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** The tasks and the clock at one moment. */
data class Snapshot(val state: State, val now: Now)

/** Who sent a command. */
enum class Surface { APP, PANEL, SHARE, NOTIFICATION, SYNC }

/** How a command ended. Everybody who cares hears of it through [Quests.results]. */
sealed interface CommandResult {
    val surface: Surface

    data class Saved(val decision: Decision, override val surface: Surface) : CommandResult

    /** Nothing was saved, for example because the phone's storage is full. */
    data class Failed(override val surface: Surface) : CommandResult
}

/**
 * What the screens, the panel and notifications talk to. It adds the clock and new ids to the
 * rules, and tells everybody what happened.
 *
 * @param scope lives as long as the app. A change is saved to its end, and everybody hears of it,
 * even when the screen that asked for it is gone.
 */
class Quests(
    private val repository: TaskRepository,
    settings: SettingsRepository,
    private val scope: CoroutineScope,
    private val logger: Logger,
    private val clock: Clock = Clock.System,
    private val zone: () -> TimeZone = TimeZone::currentSystemDefault
) {
    private val ruleSettings = settings.settings.map { it.rules }.distinctUntilChanged()
    private val oneAtATime = Mutex()
    private val mutableResults = MutableSharedFlow<CommandResult>(extraBufferCapacity = BUFFER)

    val results: SharedFlow<CommandResult> = mutableResults.asSharedFlow()

    /** Again after every change, and every minute for the texts that count down. */
    val snapshots: Flow<Snapshot> =
        combine(repository.state, ruleSettings, everyMinute()) { state, settings, _ ->
            Snapshot(state.copy(settings = settings), now(settings))
        }

    fun pushHistory(id: TaskId): Flow<List<PushEvent>> = repository.pushHistory(id)

    suspend fun today(): LocalDate = now(ruleSettings.first()).today

    /** Commands are carried out in the order in which they were sent. */
    suspend fun send(command: Command, surface: Surface = Surface.APP): CommandResult =
        finish(surface, mutableResults::emit) {
            val settings = ruleSettings.first()
            val context = RuleContext(now(settings)) { Uuid.random().toString() }
            CommandResult.Saved(repository.run(command, settings, context), surface)
        }

    /** Takes [decision] back. It fits only a short time after it, as the 5 second Undo does. */
    suspend fun undo(decision: Decision, surface: Surface = Surface.APP): Boolean =
        finish(surface) {
            repository.save(undo(decision.before, decision.effects), clock.now())
            CommandResult.Saved(decision, surface)
        } is CommandResult.Saved

    /** Opens the day now, and again at each day boundary for as long as the caller waits. */
    suspend fun keepDayOpen() = snapshots.map { it.now.today }.distinctUntilChanged()
        .collect { send(Command.OpenApp) }

    // Undispatched, so that the place in the queue is taken before the caller goes on.
    private suspend fun finish(
        surface: Surface,
        tell: suspend (CommandResult) -> Unit = {},
        change: suspend () -> CommandResult
    ): CommandResult = scope.async(start = CoroutineStart.UNDISPATCHED) {
        oneAtATime.withLock { attempt(surface, change) }.also { tell(it) }
    }.await()

    // Room has no common exception type for all the ways in which saving can fail.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun attempt(
        surface: Surface,
        change: suspend () -> CommandResult
    ): CommandResult = try {
        change()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logger.error(Event.CHANGE_NOT_SAVED, e)
        CommandResult.Failed(surface)
    }

    private fun now(settings: Settings) = Now(clock.now(), zone(), settings.dayBoundary)

    private fun everyMinute(): Flow<Unit> = flow {
        while (true) {
            emit(Unit)
            val intoTheMinute = clock.now().toEpochMilliseconds().mod(MINUTE_MS)
            delay((MINUTE_MS - intoTheMinute).milliseconds)
        }
    }

    private companion object {
        const val BUFFER = 64
        val MINUTE_MS = 1.minutes.inWholeMilliseconds
    }
}
