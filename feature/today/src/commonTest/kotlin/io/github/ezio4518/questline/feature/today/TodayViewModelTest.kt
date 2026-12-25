package io.github.ezio4518.questline.feature.today

import io.github.ezio4518.questline.core.rules.parseQuickAdd
import io.github.ezio4518.questline.core.testing.FakeClock
import io.github.ezio4518.questline.core.testing.InMemoryTaskRepository
import io.github.ezio4518.questline.core.testing.testQuests
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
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

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModelTest {
    private val main = StandardTestDispatcher()
    private val now = sampleNow()
    private val repository = InMemoryTaskRepository(fakeState(now))

    @BeforeTest
    fun setMain() = Dispatchers.setMain(main)

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    private fun TestScope.openViewModel(): TodayViewModel {
        val quests = testQuests(repository, backgroundScope, FakeClock(now.instant), now.zone)
        val viewModel = TodayViewModel(quests, main)
        backgroundScope.launch { viewModel.state.collect() }
        return viewModel
    }

    private val TodayViewModel.shown: TodayState get() = assertNotNull(state.value)

    @Test
    fun itIsEmptyUntilTheFirstRead() = runTest(main) {
        val viewModel = openViewModel()
        assertNull(viewModel.state.value)

        runCurrent()

        assertEquals(1, viewModel.shown.mainDone)
        assertEquals(4, viewModel.shown.mainTotal)
    }

    @Test
    fun aTickCountsAndCanBeTakenBack() = runTest(main) {
        val viewModel = openViewModel()
        runCurrent()
        val id = viewModel.shown.tiers.first().tasks.first().id

        viewModel.changeDone(id, true)
        runCurrent()
        assertEquals(2, viewModel.shown.mainDone)

        viewModel.changeDone(id, false)
        runCurrent()
        assertEquals(1, viewModel.shown.mainDone)
    }

    @Test
    fun anAddedTaskShowsUp() = runTest(main) {
        val viewModel = openViewModel()
        runCurrent()

        viewModel.add(parseQuickAdd("Call the bank !", now.today))
        runCurrent()

        assertEquals("Call the bank", viewModel.shown.tiers.first().tasks.last().title)
    }
}
