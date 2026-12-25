package io.github.ezio4518.questline.feature.vault

import io.github.ezio4518.questline.core.rules.parseQuickAdd
import io.github.ezio4518.questline.core.testing.FakeClock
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class VaultViewModelTest {
    private val main = StandardTestDispatcher()
    private val today = LocalDate(2026, 12, 24)

    @BeforeTest
    fun setMain() = Dispatchers.setMain(main)

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    @Test
    fun aTaskWithoutADayStaysHereAndCanBeFound() = runTest(main) {
        val clock = FakeClock(Instant.parse("2026-12-24T10:00:00Z"))
        val viewModel =
            VaultViewModel(testQuests(InMemoryTaskRepository(), backgroundScope, clock), main)
        backgroundScope.launch { viewModel.state.collect() }

        for (typed in listOf("Learn Kannada", "Pay rent tmrw", "Backup photos")) {
            viewModel.add(parseQuickAdd(typed, today))
            runCurrent()
            clock.instant = Instant.fromEpochSeconds(clock.instant.epochSeconds + 1)
        }

        val vault = assertNotNull(viewModel.state.value)
        assertEquals(listOf("Backup photos", "Learn Kannada"), vault.tasks.map { it.title })
        assertEquals(listOf("Learn Kannada"), vault.matching(" kann ").map { it.title })
        assertEquals(vault.tasks, vault.matching("  "))
        assertEquals(emptyList(), vault.matching("rent"))
    }
}
