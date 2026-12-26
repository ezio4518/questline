package io.github.ezio4518.questline.feature.rituals

import io.github.ezio4518.questline.core.data.CommandResult
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.model.CalendarSnapshot
import io.github.ezio4518.questline.core.model.Ritual
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.testing.FakeClock
import io.github.ezio4518.questline.core.testing.InMemoryTaskRepository
import io.github.ezio4518.questline.core.testing.testQuests
import io.github.ezio4518.questline.feature.components.TaskRowState
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class RitualViewModelsTest {
    private val main = StandardTestDispatcher()
    private val day = sampleDay()
    private val time = TestTimeSource()
    private lateinit var quests: Quests

    @BeforeTest
    fun setMain() = Dispatchers.setMain(main)

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    private fun runDay(test: suspend TestScope.() -> Unit) = runTest(main) {
        val repository = InMemoryTaskRepository(day.state)
        quests = testQuests(repository, backgroundScope, FakeClock(day.now.instant))
        test()
    }

    private fun TestScope.openLockIn(): LockInViewModel {
        val viewModel = LockInViewModel(quests, flowOf(CalendarSnapshot.Off), time, main)
        backgroundScope.launch { viewModel.state.collect() }
        runCurrent()
        return viewModel
    }

    private val LockInViewModel.shown: LockInState get() = assertNotNull(state.value)

    private fun List<TaskRowState>.titles() = map { it.title }

    @Test
    fun aKeptTaskJoinsItsTier() = runDay {
        val lockIn = openLockIn()
        assertEquals(
            listOf("Submit visa form", "Reply to CA about taxes"),
            lockIn.shown.carried.titles()
        )
        assertEquals(
            listOf("Finish Q4 planning doc"),
            lockIn.shown.tiers.first().tasks.titles()
        )
        assertEquals(105, lockIn.shown.plannedMin)

        lockIn.keep(TaskId("Submit visa form"))
        runCurrent()

        assertEquals(listOf("Reply to CA about taxes"), lockIn.shown.carried.titles())
        assertEquals(
            listOf("Submit visa form", "Finish Q4 planning doc"),
            lockIn.shown.tiers.first().tasks.titles()
        )
    }

    @Test
    fun onlyTheEndOfARitualIsSaved() = runDay {
        val results = mutableListOf<CommandResult>()
        backgroundScope.launch { quests.results.collect(results::add) }
        val lockIn = openLockIn()
        time += 40.seconds
        assertEquals(emptyList(), results)

        lockIn.finish()
        runCurrent()

        val saved = assertIs<CommandResult.Saved>(results.single())
        assertEquals(Command.FinishRitual(Ritual.LOCK_IN, 40), saved.decision.command)
        assertEquals(day.now.today, quests.snapshots.first().state.day.lastLockInDate)
    }

    @Test
    fun wrapUpShowsTodayAndTomorrow() = runDay {
        val wrapUp = WrapUpViewModel(quests, time, main)
        backgroundScope.launch { wrapUp.state.collect() }
        runCurrent()

        val state = assertNotNull(wrapUp.state.value)
        assertEquals(listOf("Pay electricity bill"), state.done.titles())
        assertEquals(4, state.open.size)
        assertEquals(listOf(Tier.MAIN, Tier.MAIN, Tier.SIDE, Tier.SIDE), state.open.map { it.tier })
        assertEquals(listOf("Fly to Goa"), state.tomorrow.titles())
    }
}
