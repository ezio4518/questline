package io.github.ezio4518.questline.feature.onboarding

import androidx.lifecycle.SavedStateHandle
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.CalendarSettings
import io.github.ezio4518.questline.core.model.Intro
import io.github.ezio4518.questline.core.model.IntroStep
import io.github.ezio4518.questline.core.model.PanelHealth
import io.github.ezio4518.questline.core.model.PanelSettings
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.parseQuickAdd
import io.github.ezio4518.questline.core.rules.toNewTask
import io.github.ezio4518.questline.core.testing.FakeClock
import io.github.ezio4518.questline.core.testing.FakeNoticeCare
import io.github.ezio4518.questline.core.testing.FakePanelCare
import io.github.ezio4518.questline.core.testing.InMemorySettingsRepository
import io.github.ezio4518.questline.core.testing.InMemoryTaskRepository
import io.github.ezio4518.questline.core.testing.testQuests
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {
    private val main = StandardTestDispatcher()
    private val clock = FakeClock(Instant.parse("2026-12-24T10:00:00Z"))
    private val settings = InMemorySettingsRepository(AppSettings(intro = Intro.OPEN))
    private val panel = FakePanelCare()
    private val saved = SavedStateHandle()
    private val left = mutableListOf<Pair<IntroStep, Boolean>>()
    private lateinit var quests: Quests

    @BeforeTest
    fun setMain() = Dispatchers.setMain(main)

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    private fun runPages(test: suspend TestScope.(OnboardingViewModel) -> Unit) = runTest(main) {
        quests = testQuests(InMemoryTaskRepository(), backgroundScope, clock, settings = settings)
        test(open())
    }

    private fun TestScope.open(): OnboardingViewModel {
        val viewModel = OnboardingViewModel(
            quests = quests,
            repository = settings,
            care = PhoneCare(panel, FakeNoticeCare()),
            saved = saved,
            onLeave = { step, isDone -> left += step to isDone },
            worker = main
        )
        backgroundScope.launch { viewModel.state.collect() }
        runCurrent()
        return viewModel
    }

    private val OnboardingViewModel.now get() = assertNotNull(state.value)

    private fun TestScope.after(action: () -> Unit) {
        action()
        runCurrent()
    }

    private suspend fun add(typed: String) =
        quests.send(Command.Add(parseQuickAdd(typed, quests.today()).toNewTask()))

    private suspend fun tasks() = quests.snapshots.first().state.tasks

    @Test
    fun aUserCanSkipEverythingAndReachesTheApp() = runPages { pages ->
        after { pages.next(isDone = false) }
        after { pages.skipPictures() }
        after { pages.next() }
        after { pages.next() }
        assertEquals(IntroStep.FIRST_TASK, pages.now.step)
        after { pages.next(isDone = false) }

        assertEquals(Intro.DONE, settings.settings.value.intro)
        assertEquals(emptyList(), tasks())
        val expected = listOf(
            IntroStep.WELCOME to false,
            IntroStep.TIERS to false,
            IntroStep.RHYTHM to true,
            IntroStep.PHONE to true,
            IntroStep.FIRST_TASK to false
        )
        assertEquals(expected, left)
    }

    @Test
    fun theFirstTaskIsOnTopOfTodayAndOnlyOnce() = runPages { pages ->
        saved["step"] = IntroStep.FIRST_TASK
        after {
            pages.finish(" Call the bank ")
            pages.finish(" Call the bank ")
        }

        val task = tasks().single()
        assertEquals("Call the bank", task.title)
        assertEquals(Tier.MAIN, task.tier)
        assertEquals(quests.today(), task.plannedDate)
        assertEquals(Intro.DONE, settings.settings.value.intro)
    }

    @Test
    fun aSecondTapSkipsNoPage() = runPages { pages ->
        after {
            pages.next()
            pages.next()
        }
        assertEquals(IntroStep.TIERS, pages.now.step)
    }

    @Test
    fun whoBringsTasksAlongOnlySetsUpThePhone() = runPages { pages ->
        add("Gym")
        after { pages.signedIn() }

        assertEquals(IntroStep.PHONE, pages.now.step)
        assertEquals(true, pages.now.isLast)
        after { pages.next() }
        assertEquals(Intro.DONE, settings.settings.value.intro)
    }

    @Test
    fun whoSignsInWithoutTasksSeesAllPages() = runPages { pages ->
        after { pages.signedIn() }
        assertEquals(IntroStep.TIERS, pages.now.step)
        assertEquals(IntroStep.entries, pages.now.steps)
    }

    @Test
    fun backLeadsToThePageBeforeAndNotBeyondTheFirst() = runPages { pages ->
        after { pages.next() }
        after { pages.back() }
        after { pages.back() }
        assertEquals(IntroStep.WELCOME, pages.now.step)
    }

    @Test
    fun thePageIsStillOpenAfterAndroidEndedTheApp() = runPages { pages ->
        after { pages.next() }
        assertEquals(IntroStep.TIERS, open().now.step)
    }

    /** Or Today would warn of it right after the start, and offer it once more. */
    @Test
    fun aPanelThatThePhoneDidNotAllowIsOff() = runPages { pages ->
        panel.health.value = PanelHealth(isAllowed = false)
        after { pages.turnPanelOn() }
        assertEquals(true, settings.settings.value.panel.isOn)
        assertEquals(false, pages.now.hasPanel)

        saved["step"] = IntroStep.FIRST_TASK
        after { pages.next(isDone = false) }

        val now = settings.settings.value
        assertEquals(PanelSettings(isOn = false, isOffered = false), now.panel)
        assertEquals(CalendarSettings(isOn = false, isOffered = false), now.calendar)
    }
}
