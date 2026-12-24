package io.github.ezio4518.questline.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.time.Instant

class TaskTest {
    private val task = Task(
        id = TaskId("task-1"),
        title = "Submit visa form",
        tier = Tier.MAIN,
        rank = Rank("a"),
        createdAt = Instant.fromEpochSeconds(0)
    )

    @Test
    fun pushCountStaysBetween0And3() {
        for (count in 0..3) {
            assertEquals(count, task.copy(pushCount = count).pushCount)
        }
        for (count in listOf(-1, 4)) {
            assertFailsWith<IllegalArgumentException>("pushCount $count") {
                task.copy(pushCount = count)
            }
        }
    }

    @Test
    fun tierIsMainSideOrBonusInThatOrder() {
        assertEquals(listOf("MAIN", "SIDE", "BONUS"), Tier.entries.map { it.name })
    }

    @Test
    fun bonusKeepsTheCountItCameWith() {
        val dragged = task.copy(pushCount = 2).copy(tier = Tier.BONUS)

        assertEquals(2, dragged.pushCount)
    }

    @Test
    fun titleHas1To140Characters() {
        for (length in listOf(1, 140)) {
            assertEquals(length, task.copy(title = "x".repeat(length)).title.length)
        }
        for (title in listOf("", "   ", "x".repeat(141))) {
            assertFailsWith<IllegalArgumentException>("title of ${title.length}") {
                task.copy(title = title)
            }
        }
    }

    @Test
    fun errorsNeverHoldTheTitle() {
        val title = "secret ".repeat(30)

        val error = assertFailsWith<IllegalArgumentException> { task.copy(title = title) }

        assertFalse(error.message.orEmpty().contains("secret"))
    }

    @Test
    fun estimateIsEmptyOr5To480Minutes() {
        for (minutes in listOf(null, 5, 480)) {
            assertEquals(minutes, task.copy(estimateMin = minutes).estimateMin)
        }
        for (minutes in listOf(0, 4, 481)) {
            assertFailsWith<IllegalArgumentException>("estimate $minutes") {
                task.copy(estimateMin = minutes)
            }
        }
    }

    @Test
    fun onlyAPushedTaskNeedsADecision() {
        assertEquals(3, task.copy(pushCount = 3, needsDecision = true).pushCount)
        assertFailsWith<IllegalArgumentException> { task.copy(needsDecision = true) }
    }

    @Test
    fun newTaskIsOpenInTheVaultWithNoPushes() {
        assertEquals(TaskStatus.Open, task.status)
        assertEquals(null, task.plannedDate)
        assertEquals(0, task.pushCount)
    }

    @Test
    fun copyLeavesTheOriginalAsItWas() {
        val pushed = task.copy(pushCount = 1)

        assertEquals(0, task.pushCount)
        assertEquals(1, pushed.pushCount)
    }
}
