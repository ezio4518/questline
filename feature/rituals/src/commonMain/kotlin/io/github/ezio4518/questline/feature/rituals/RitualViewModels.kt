package io.github.ezio4518.questline.feature.rituals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.model.CalendarSnapshot
import io.github.ezio4518.questline.core.model.Ritual
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.feature.components.asScreenState
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What both rituals do at the end. To leave one without that changes nothing. */
abstract class RitualViewModel(
    private val ritual: Ritual,
    private val quests: Quests,
    time: TimeSource
) : ViewModel() {
    private val opened = time.markNow()

    fun finish() {
        val seconds = opened.elapsedNow().inWholeSeconds.toInt()
        viewModelScope.launch { quests.send(Command.FinishRitual(ritual, seconds)) }
    }
}

class LockInViewModel(
    quests: Quests,
    calendar: Flow<CalendarSnapshot>,
    time: TimeSource = TimeSource.Monotonic,
    worker: CoroutineDispatcher = Dispatchers.Default
) : RitualViewModel(Ritual.LOCK_IN, quests, time) {
    private val kept = MutableStateFlow(emptySet<TaskId>())

    val state: StateFlow<LockInState?> =
        combine(quests.snapshots, kept, calendar, ::lockInState)
            .asScreenState(viewModelScope, worker)

    /** The task stays as it is, and the question about it goes away. */
    fun keep(id: TaskId) = kept.update { it + id }
}

class WrapUpViewModel(
    quests: Quests,
    time: TimeSource = TimeSource.Monotonic,
    worker: CoroutineDispatcher = Dispatchers.Default
) : RitualViewModel(Ritual.WRAP_UP, quests, time) {
    val state: StateFlow<WrapUpState?> =
        quests.snapshots.map(::wrapUpState).asScreenState(viewModelScope, worker)
}
