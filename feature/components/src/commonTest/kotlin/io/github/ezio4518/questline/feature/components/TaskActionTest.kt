package io.github.ezio4518.questline.feature.components

import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.core.model.Rank
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.words.GenZWords
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

class TaskActionTest {
    private val today = LocalDate(2026, 12, 24)
    private val at = Instant.parse("2026-12-24T12:00:00Z")
    private val task = Task(TaskId("a"), "Gym", Tier.SIDE, Rank("i"), at, plannedDate = today)

    private fun Task.row() = toRowState(today)

    private fun Task.menu() = row().menu.map { GenZWords.label(it) }

    @Test
    fun aTaskOfToday() {
        assertEquals(
            listOf(
                "Push",
                "Pick a date",
                "Move to The Vault",
                "Move to Main Quest",
                "Move to Bonus Quest",
                "Duplicate",
                "Delete"
            ),
            task.menu()
        )
        assertEquals(TaskAction.ChangeDone(task.id, true), task.row().swipeRight)
        assertEquals(TaskAction.Push(task.id), task.row().swipeLeft)
    }

    @Test
    fun aTaskThatAnEarlierDayLeftCountsAsToday() {
        assertEquals(Place.TODAY, task.copy(plannedDate = LocalDate(2026, 12, 20)).row().place)
    }

    @Test
    fun aTaskOfALaterDayCanNotBePushed() {
        val later = task.copy(plannedDate = LocalDate(2026, 12, 25))

        assertEquals("Do it today", later.menu().first())
        assertNull(later.row().swipeLeft)
    }

    @Test
    fun aTaskInTheVault() {
        val kept = task.copy(plannedDate = null)

        assertEquals(listOf("Do it today", "Pick a date", "Duplicate", "Delete"), kept.menu())
        assertEquals(TaskAction.PlanToday(task.id), kept.row().swipeRight)
    }

    @Test
    fun aDoneTask() {
        val done = task.copy(status = TaskStatus.Done(at, Outcome.ON_TIME))

        assertEquals(listOf("Duplicate", "Delete"), done.menu())
        assertNull(done.row().swipeRight)
        assertNull(done.row().swipeLeft)
    }
}
