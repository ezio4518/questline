package io.github.ezio4518.questline.feature.prompts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ezio4518.questline.core.data.CommandResult
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.Snapshot
import io.github.ezio4518.questline.core.data.Surface
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.AskToConfirmPush
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.NewTask
import io.github.ezio4518.questline.core.rules.TaskDetails
import io.github.ezio4518.questline.core.rules.undoWouldLose
import io.github.ezio4518.questline.core.words.CalendarTexts
import io.github.ezio4518.questline.feature.components.Cheer
import io.github.ezio4518.questline.feature.components.MeetingState
import io.github.ezio4518.questline.feature.components.TaskAction
import io.github.ezio4518.questline.feature.components.asScreenState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Carries out what the user does to a task on any screen, asks when the rules need an answer, and
 * says what happened.
 *
 * @param surface who this one speaks for. It stays silent about what another surface did.
 *
 * [saved] outlives the app being closed by the system, so an open question comes back with it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PromptsViewModel(
    private val quests: Quests,
    private val saved: SavedStateHandle,
    private val surface: Surface,
    worker: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    private val mutableMessage = MutableStateFlow<Message?>(null)

    val message: StateFlow<Message?> = mutableMessage.asStateFlow()

    private val mutableCheers = MutableSharedFlow<Cheer>(extraBufferCapacity = CHEERS)

    /** Only for a screen that is there at that moment. An old success is not celebrated later. */
    val cheers: SharedFlow<Cheer> = mutableCheers.asSharedFlow()

    /** The task whose details are open. */
    val openTask: StateFlow<String?> = saved.getStateFlow(OPEN, null)

    /**
     * Final Boss comes from the task itself. It is there again after a restart, and it can't be
     * closed without a choice. The calendar opens above it, and closing that leads back to it.
     */
    val prompt: StateFlow<Prompt?> = combine(
        quests.snapshots,
        saved.getStateFlow<String?>(PICKING, null),
        saved.getStateFlow<String?>(CONFIRMING, null)
    ) { snapshot, picking, confirming ->
        snapshot.pickDate(picking) ?: snapshot.confirmPush(confirming) ?: snapshot.finalBoss()
    }
        .distinctUntilChanged()
        .flatMapLatest { if (it is Prompt.FinalBoss) it.withHistory() else flowOf(it) }
        .asScreenState(viewModelScope, worker)

    init {
        viewModelScope.launch { quests.results.collect(::react) }
    }

    fun act(action: TaskAction) {
        when (action) {
            is TaskAction.Open -> saved[OPEN] = action.id.value
            is TaskAction.ChangeDone ->
                send(if (action.done) Command.Complete(action.id) else Command.Reopen(action.id))

            is TaskAction.Push -> send(Command.Push(action.id, toMain = action.toMain))
            is TaskAction.PlanToday ->
                viewModelScope.launch {
                    quests.send(Command.PickDate(action.id, quests.today()), surface)
                }

            is TaskAction.PickDate -> when (val date = action.date) {
                null -> saved[PICKING] = action.id.value
                else -> send(Command.PickDate(action.id, date))
            }

            is TaskAction.SendToVault -> send(Command.SendToVault(action.id))
            is TaskAction.Move -> send(Command.Move(action.id, action.tier, action.below))
            is TaskAction.Duplicate -> send(Command.Duplicate(action.id))
            is TaskAction.Delete -> send(Command.Delete(action.id))
        }
    }

    /** A task for the day of [meeting], to get ready for it or in its place. */
    fun addTask(meeting: MeetingState, isPrep: Boolean) {
        viewModelScope.launch {
            val title = if (isPrep) CalendarTexts.prep(meeting.title) else meeting.title
            val task = NewTask(
                details = TaskDetails(title.take(Task.MAX_TITLE_LENGTH)),
                plannedDate = maxOf(meeting.date, quests.today()),
                tier = if (isPrep) Tier.MAIN else Tier.SIDE,
                linkedEventId = meeting.link.id
            )
            quests.send(Command.Add(task), surface)
        }
    }

    /** An open question closes with any answer. Only the choice of a day leads on to one. */
    fun answer(answer: PromptAnswer) {
        saved[PICKING] = null
        saved[CONFIRMING] = null
        when (answer) {
            is PromptAnswer.Push -> send(Command.Push(answer.id, confirmed = true))
            is PromptAnswer.Date -> send(Command.PickDate(answer.id, answer.date))
            is PromptAnswer.Choose -> decide(answer.id, answer.choice)
            PromptAnswer.Close -> Unit
        }
    }

    private fun decide(id: TaskId, choice: FinalBossChoice) = when (choice) {
        FinalBossChoice.DO_IT_TODAY -> send(Command.DoItToday(id))
        FinalBossChoice.PICK_DATE -> act(TaskAction.PickDate(id))
        FinalBossChoice.SEND_TO_VAULT -> send(Command.SendToVault(id))
        FinalBossChoice.LET_GO -> send(Command.LetGo(id))
    }

    fun closeTask() {
        saved[OPEN] = null
    }

    fun undo(message: Message) {
        val decision = message.undo ?: return
        forget(message)
        viewModelScope.launch {
            if (!quests.undo(decision, surface)) {
                mutableMessage.value =
                    notSaved()
            }
        }
    }

    /** A newer message stays. */
    fun forget(message: Message) {
        mutableMessage.compareAndSet(message, null)
    }

    private fun send(command: Command) {
        viewModelScope.launch { quests.send(command, surface) }
    }

    private fun react(result: CommandResult) {
        val isOurs = result.surface == surface
        val decision = (result as? CommandResult.Saved)?.decision
        val question = decision?.effects?.firstNotNullOfOrNull { it as? AskToConfirmPush }
        if (isOurs && question != null) saved[CONFIRMING] = question.id.value

        if (isOurs) decision?.cheer()?.let(mutableCheers::tryEmit)

        val news = if (decision == null) notSaved() else decision.message()
        val undo = mutableMessage.value?.undo
        if (isOurs && news != null) {
            mutableMessage.value = news
        } else if (decision != null && undo != null) {
            if (undoWouldLose(decision.effects, undo.effects)) mutableMessage.value = null
        }
    }

    private fun Prompt.FinalBoss.withHistory(): Flow<Prompt> =
        quests.pushHistory(id).map { copy(since = it.startOfLast(pushCount)) }

    private companion object {
        const val CHEERS = 8
        const val OPEN = "open"
        const val PICKING = "picking"
        const val CONFIRMING = "confirming"
    }
}

private fun notSaved() = Message(undo = null) { it.notSaved }

private fun Snapshot.open(id: String?): Task? =
    state.tasks.find { it.id.value == id && it.status == TaskStatus.Open }

private fun Snapshot.pickDate(id: String?): Prompt? = open(id)?.let {
    Prompt.PickDate(it.id, planned = maxOf(it.plannedDate ?: now.today, now.today), now.today)
}

private fun Snapshot.confirmPush(id: String?): Prompt? =
    open(id)?.let { Prompt.ConfirmPush(it.id, it.title) }

private fun Snapshot.finalBoss(): Prompt? = state.tasks
    .filter { it.needsDecision && it.status == TaskStatus.Open }
    .minByOrNull { it.createdAt }
    ?.let { Prompt.FinalBoss(it.id, it.title, it.pushCount, since = null, now.today) }
