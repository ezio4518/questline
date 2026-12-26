package io.github.ezio4518.questline.feature.onboarding

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ezio4518.questline.core.data.NoticeCare
import io.github.ezio4518.questline.core.data.PanelCare
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.data.Snapshot
import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.Intro
import io.github.ezio4518.questline.core.model.IntroStep
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.NewTask
import io.github.ezio4518.questline.core.rules.TaskDetails
import io.github.ezio4518.questline.feature.components.asScreenState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private const val STEP = "step"

/** What the phone allows the app. */
class PhoneCare(val panel: PanelCare, val notices: NoticeCare)

/** @param onLeave hears whether the user did what a page is for, or skipped it. */
class OnboardingViewModel(
    private val quests: Quests,
    private val repository: SettingsRepository,
    private val care: PhoneCare,
    private val saved: SavedStateHandle,
    private val onLeave: suspend (IntroStep, isDone: Boolean) -> Unit,
    worker: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    private val step = saved.getStateFlow(STEP, IntroStep.WELCOME)
    private var leaving: Job? = null

    val state: StateFlow<OnboardingState?> = combine(
        step,
        quests.snapshots.map { it.steps }.distinctUntilChanged(),
        repository.settings,
        care.panel.health,
        care.notices.health,
        ::OnboardingState
    ).asScreenState(viewModelScope, worker)

    fun change(change: (AppSettings) -> AppSettings) {
        viewModelScope.launch { repository.update(change) }
    }

    fun turnPanelOn() {
        change { it.copy(panel = it.panel.answered(isOn = true)) }
        if (!care.panel.health.value.isAllowed) care.panel.askToShow()
    }

    fun openBatterySettings() = care.panel.openBatterySettings()

    /** Who brings tasks along knows the app, and only the phone is new. */
    fun signedIn() = leave(isDone = true) {
        if (quests.snapshots.first().hasTasks) IntroStep.PHONE else IntroStep.TIERS
    }

    fun next(isDone: Boolean = true) = leave(isDone) {
        val steps = quests.snapshots.first().steps
        steps.getOrNull(steps.indexOf(step.value) + 1)
    }

    fun skipPictures() = leave(isDone = false) { IntroStep.RHYTHM }

    fun back() {
        if (step.value != IntroStep.WELCOME) {
            saved[STEP] = IntroStep.entries[step.value.ordinal - 1]
        }
    }

    /** @param title of the first task. */
    fun finish(title: String) = leave(isDone = true) {
        val task = NewTask(TaskDetails(title.trim()), quests.today(), Tier.MAIN)
        quests.send(Command.Add(task))
        null
    }

    /**
     * One at a time, or a second tap would skip a page or add the first task twice.
     *
     * @param next null after the last page.
     */
    private fun leave(isDone: Boolean, next: suspend () -> IntroStep?) {
        if (leaving?.isActive == true) return
        leaving = viewModelScope.launch {
            val left = step.value
            val then = next()
            onLeave(left, isDone)
            if (then == null) close() else saved[STEP] = then
        }
    }

    /** The user has seen what there is, so Today offers nothing more and warns of nothing. */
    private suspend fun close() {
        val mayShow = care.panel.health.value.isAllowed
        repository.update {
            it.copy(
                intro = Intro.DONE,
                panel = it.panel.answered(isOn = it.panel.isOn && mayShow),
                calendar = it.calendar.answered(isOn = it.calendar.isOn)
            )
        }
    }
}

private val Snapshot.hasTasks: Boolean
    get() = state.tasks.any { it.status == TaskStatus.Open }

private val Snapshot.steps: List<IntroStep>
    get() = if (hasTasks) IntroStep.entries - IntroStep.FIRST_TASK else IntroStep.entries
