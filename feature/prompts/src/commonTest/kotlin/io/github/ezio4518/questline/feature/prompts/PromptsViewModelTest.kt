package io.github.ezio4518.questline.feature.prompts

import androidx.lifecycle.SavedStateHandle
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.Surface
import io.github.ezio4518.questline.core.model.EventId
import io.github.ezio4518.questline.core.model.EventLink
import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.core.model.Rank
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.NewTask
import io.github.ezio4518.questline.core.rules.State
import io.github.ezio4518.questline.core.rules.TaskDetails
import io.github.ezio4518.questline.core.testing.FakeClock
import io.github.ezio4518.questline.core.testing.InMemoryTaskRepository
import io.github.ezio4518.questline.core.testing.testQuests
import io.github.ezio4518.questline.core.words.GenZWords
import io.github.ezio4518.questline.feature.components.Cheer
import io.github.ezio4518.questline.feature.components.MeetingState
import io.github.ezio4518.questline.feature.components.TaskAction
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate

private val NOON = Instant.parse("2026-12-25T12:00:00Z")
private val TODAY = LocalDate(2026, 12, 25)
private val TOMORROW = LocalDate(2026, 12, 26)
private val ID = TaskId("gym")

@OptIn(ExperimentalCoroutinesApi::class)
class PromptsViewModelTest {
    private val main = StandardTestDispatcher()
    private val gym = Task(ID, "Gym", Tier.SIDE, Rank("i"), NOON, plannedDate = TODAY)
    private lateinit var repository: InMemoryTaskRepository
    private lateinit var quests: Quests
    private lateinit var viewModel: PromptsViewModel

    @BeforeTest
    fun setMain() = Dispatchers.setMain(main)

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    private fun TestScope.start(task: Task, saved: SavedStateHandle = SavedStateHandle()) {
        repository = InMemoryTaskRepository(State(tasks = listOf(task)))
        quests = testQuests(repository, backgroundScope, FakeClock(NOON))
        viewModel = PromptsViewModel(quests, saved, Surface.APP, main)
        backgroundScope.launch { viewModel.prompt.collect() }
        runCurrent()
    }

    private fun TestScope.act(action: TaskAction) {
        viewModel.act(action)
        runCurrent()
    }

    private val task: Task get() = repository.state.value.tasks.single()
    private val text: String? get() = viewModel.message.value?.text?.invoke(GenZWords)

    private fun TestScope.undo() {
        viewModel.undo(assertNotNull(viewModel.message.value))
        runCurrent()
    }

    @Test
    fun aPushSaysWhatHappenedAndCanBeTakenBack() = runTest(main) {
        start(gym)

        act(TaskAction.Push(ID))
        assertEquals("↻1 Snoozed 😴", text)
        assertEquals(TOMORROW, task.plannedDate)

        undo()
        assertEquals(gym, task)
        assertNull(viewModel.message.value)
    }

    @Test
    fun undoIsGoneOnceItWouldTakeBackALaterChange() = runTest(main) {
        start(gym)
        act(TaskAction.Push(ID))

        quests.send(Command.Edit(ID) { it.copy(estimateMin = 30) })
        runCurrent()

        assertNull(viewModel.message.value)
        assertEquals(30, task.estimateMin)
    }

    @Test
    fun whatAnotherSurfaceDidIsNotAnnounced() = runTest(main) {
        start(gym)

        quests.send(Command.Push(ID), Surface.PANEL)
        runCurrent()

        assertEquals(TOMORROW, task.plannedDate)
        assertNull(viewModel.message.value)
    }

    @Test
    fun undoIsAlsoGoneWhenAnotherSurfaceChangedTheTask() = runTest(main) {
        start(gym)
        act(TaskAction.Push(ID))

        quests.send(Command.SendToVault(ID), Surface.PANEL)
        runCurrent()

        assertNull(viewModel.message.value)
        assertNull(task.plannedDate)
    }

    @Test
    fun undoStaysAfterAChangeOfSomethingElse() = runTest(main) {
        start(gym)
        act(TaskAction.Push(ID))

        quests.send(Command.AddItem(ID, "Shoes"))
        runCurrent()
        assertEquals("↻1 Snoozed 😴", text)

        undo()
        assertEquals(gym, task)
    }

    @Test
    fun theSecondPushSaysThatTheTaskWentUp() = runTest(main) {
        start(gym.copy(pushCount = 1))

        act(TaskAction.Push(ID))

        assertEquals("↻2 Ghosting it 👀 · now in Main Quest", text)
    }

    @Test
    fun aMainQuestIsPushedOnlyAfterAYes() = runTest(main) {
        start(gym.copy(tier = Tier.MAIN))

        act(TaskAction.Push(ID))
        assertEquals(Prompt.ConfirmPush(ID, "Gym"), viewModel.prompt.value)
        assertEquals(TODAY, task.plannedDate)

        viewModel.answer(PromptAnswer.Close)
        runCurrent()
        assertNull(viewModel.prompt.value)
        assertEquals(TODAY, task.plannedDate)

        act(TaskAction.Push(ID))
        viewModel.answer(PromptAnswer.Push(ID))
        runCurrent()
        assertNull(viewModel.prompt.value)
        assertEquals(TOMORROW, task.plannedDate)
    }

    @Test
    fun aQuestionComesBackAfterTheSystemClosedTheApp() = runTest(main) {
        val saved = SavedStateHandle()
        start(gym.copy(tier = Tier.MAIN), saved)
        act(TaskAction.Push(ID))

        start(gym.copy(tier = Tier.MAIN), saved)

        assertEquals(Prompt.ConfirmPush(ID, "Gym"), viewModel.prompt.value)
    }

    @Test
    fun theThirdPushOpensFinalBossWhichOnlyAChoiceCloses() = runTest(main) {
        start(gym.copy(pushCount = 2))

        act(TaskAction.Push(ID))
        assertIs<Prompt.FinalBoss>(viewModel.prompt.value)
        assertNull(viewModel.message.value)

        viewModel.answer(PromptAnswer.Close)
        runCurrent()
        assertIs<Prompt.FinalBoss>(viewModel.prompt.value)

        viewModel.answer(PromptAnswer.Choose(ID, FinalBossChoice.DO_IT_TODAY))
        runCurrent()
        assertNull(viewModel.prompt.value)
        assertEquals(Tier.MAIN, task.tier)
    }

    @Test
    fun closingTheCalendarLeadsBackToFinalBoss() = runTest(main) {
        start(gym.copy(pushCount = 3, needsDecision = true))

        viewModel.answer(PromptAnswer.Choose(ID, FinalBossChoice.PICK_DATE))
        runCurrent()
        assertEquals(Prompt.PickDate(ID, TODAY, TODAY), viewModel.prompt.value)

        viewModel.answer(PromptAnswer.Close)
        runCurrent()
        assertIs<Prompt.FinalBoss>(viewModel.prompt.value)

        viewModel.answer(PromptAnswer.Choose(ID, FinalBossChoice.PICK_DATE))
        viewModel.answer(PromptAnswer.Date(ID, TOMORROW))
        runCurrent()
        assertNull(viewModel.prompt.value)
        assertEquals("Moved to tomorrow", text)
        assertEquals(0, task.pushCount)
    }

    @Test
    fun lettingGoClosesTheTask() = runTest(main) {
        start(gym.copy(pushCount = 3, needsDecision = true))

        viewModel.answer(PromptAnswer.Choose(ID, FinalBossChoice.LET_GO))
        runCurrent()

        assertIs<TaskStatus.Dropped>(task.status)
        assertNull(viewModel.prompt.value)
        assertEquals("Let it go", text)
    }

    @Test
    fun theVaultAndBack() = runTest(main) {
        start(gym)

        act(TaskAction.SendToVault(ID))
        assertEquals("Moved to The Vault", text)
        assertNull(task.plannedDate)

        act(TaskAction.PlanToday(ID))
        assertEquals("Moved to today", text)
        assertEquals(TODAY, task.plannedDate)
    }

    @Test
    fun aDeletedTaskComesBackWithUndo() = runTest(main) {
        start(gym)

        act(TaskAction.Delete(ID))
        assertEquals("Deleted", text)
        assertEquals(emptyList(), repository.state.value.tasks)

        undo()
        assertEquals(gym, task)
    }

    @Test
    fun anAddedTaskSaysWhereItIs() = runTest(main) {
        start(gym)
        suspend fun add(title: String, day: LocalDate?) {
            quests.send(Command.Add(NewTask(TaskDetails(title), day)))
            runCurrent()
        }

        add("Today", TODAY)
        assertEquals("Added to today", text)
        add("Friday", LocalDate(2027, 1, 1))
        assertEquals("Added to Fri 1 Jan", text)
        add("Some day", null)
        assertEquals("Added to The Vault", text)
        add(" ", TODAY)
        assertEquals("A title can't be empty", text)
    }

    @Test
    fun aFailureIsNotKeptFromTheUser() = runTest(main) {
        start(gym)
        repository.beforeSaving = { error("disk full") }

        act(TaskAction.ChangeDone(ID, done = true))

        assertEquals(GenZWords.notSaved, text)
        assertEquals(TaskStatus.Open, task.status)
    }

    @Test
    fun anOldTimerLeavesANewMessageAlone() = runTest(main) {
        start(gym)
        act(TaskAction.ChangeDone(ID, done = true))
        val old = assertNotNull(viewModel.message.value)
        act(TaskAction.Duplicate(ID))

        viewModel.forget(old)

        assertEquals("Copied", text)
    }

    @Test
    fun aFinishedTaskIsCelebratedByItsName() = runTest(main) {
        start(gym.copy(tier = Tier.MAIN))
        val cheers = mutableListOf<Cheer>()
        backgroundScope.launch { viewModel.cheers.toList(cheers) }
        runCurrent()

        act(TaskAction.ChangeDone(ID, done = true))

        assertEquals(listOf(Cheer(Outcome.ON_TIME, isSweep = true)), cheers)
        assertEquals("First W of the day ✨", text)
        assertEquals("Gym", viewModel.message.value?.finished)

        act(TaskAction.ChangeDone(ID, done = false))
        assertEquals(1, cheers.size)
    }

    @Test
    fun whatAnotherSurfaceFinishedIsNotCelebratedHere() = runTest(main) {
        start(gym)
        val cheers = mutableListOf<Cheer>()
        backgroundScope.launch { viewModel.cheers.toList(cheers) }
        runCurrent()

        quests.send(Command.Complete(ID), Surface.PANEL)
        runCurrent()

        assertEquals(emptyList(), cheers)
    }

    @Test
    fun aPrepTaskIsAMainTaskOnTheDayOfTheMeeting() = runTest(main) {
        start(gym)
        val link = EventLink(EventId("7"), NOON, NOON)

        val meeting = MeetingState(link, TOMORROW, "Design review", detail = "")
        viewModel.addTask(meeting, isPrep = true)
        runCurrent()

        val prep = repository.state.value.tasks.last()
        assertEquals("Prep: Design review", prep.title)
        assertEquals(TOMORROW, prep.plannedDate)
        assertEquals(Tier.MAIN, prep.tier)
        assertEquals(link.id, prep.linkedEventId)

        undo()
        assertEquals(gym, task)
    }
}
