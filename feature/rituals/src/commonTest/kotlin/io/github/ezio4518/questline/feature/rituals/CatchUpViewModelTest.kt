package io.github.ezio4518.questline.feature.rituals

import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.parseQuickAdd
import io.github.ezio4518.questline.core.rules.toNewTask
import io.github.ezio4518.questline.core.testing.FakeClock
import io.github.ezio4518.questline.core.testing.InMemoryTaskRepository
import io.github.ezio4518.questline.core.testing.testQuests
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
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
class CatchUpViewModelTest {
    private val main = StandardTestDispatcher()
    private val clock = FakeClock(Instant.parse("2026-12-24T10:00:00Z"))
    private lateinit var quests: Quests
    private lateinit var missed: MissedDays

    @BeforeTest
    fun setMain() = Dispatchers.setMain(main)

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    /** Two tasks for Thursday and one for Friday, and then nobody opens the app for [days]. */
    private fun runAfter(days: Int, test: suspend TestScope.() -> Unit) = runTest(main) {
        quests = testQuests(InMemoryTaskRepository(), backgroundScope, clock)
        missed = MissedDays(quests)
        missed.startIn(backgroundScope)
        quests.send(Command.OpenApp)
        for (typed in listOf("Gym", "File taxes !", "Call mum tmrw")) {
            quests.send(Command.Add(parseQuickAdd(typed, quests.today()).toNewTask()))
        }
        clock.instant += days.days
        quests.send(Command.OpenApp)
        runCurrent()
        test()
    }

    private fun TestScope.open(): CatchUpViewModel {
        val viewModel = CatchUpViewModel(quests, missed, main)
        backgroundScope.launch { viewModel.state.collect() }
        runCurrent()
        return viewModel
    }

    private val CatchUpViewModel.titles
        get() = assertNotNull(state.value).days.associate { day ->
            day.key.toString() to day.tasks.map { it.title }
        }

    private suspend fun tasks() = quests.snapshots.first().state.tasks

    private suspend fun id(title: String): TaskId = tasks().single { it.title == title }.id

    @Test
    fun oneMissedDayIsNothingSpecial() = runAfter(days = 2) {
        assertNull(missed.tasksByDay.value)
    }

    @Test
    fun theTasksStandBelowTheirOldDays() = runAfter(days = 5) {
        val expected = mapOf(
            "2026-12-24" to listOf("File taxes", "Gym"),
            "2026-12-25" to listOf("Call mum")
        )
        assertEquals(expected, open().titles)
    }

    @Test
    fun aDecisionTakesATaskOutOfTheList() = runAfter(days = 5) {
        val catchUp = open()
        quests.send(Command.SendToVault(id("Gym")))
        quests.send(Command.Push(id("Call mum")))
        quests.send(Command.Complete(id("File taxes")))
        runCurrent()
        assertEquals(mapOf("2026-12-24" to listOf("File taxes")), catchUp.titles)
    }

    @Test
    fun allCanGoToTheVaultAtOnce() = runAfter(days = 5) {
        open().sendAllToVault()
        runCurrent()
        assertNull(missed.tasksByDay.value)
        assertEquals(listOf(null, null, null), tasks().map { it.plannedDate })
    }

    /** The rollover brought them along already, and one gap is one push. */
    @Test
    fun allCanStayToday() = runAfter(days = 5) {
        open().moveAllToToday()
        runCurrent()
        assertNull(missed.tasksByDay.value)
        assertEquals(setOf(quests.today()), tasks().map { it.plannedDate }.toSet())
        assertEquals(listOf(1, 1, 1), tasks().map { it.pushCount })
    }
}
