package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.core.model.Rank
import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class TodayListTest {
    private val done = TaskStatus.Done(Instant.fromEpochSeconds(0), Outcome.ON_TIME)

    @Test
    fun aListHoldsOneTierOfOneDayInOrder() {
        val tasks = listOf(
            task("second").copy(rank = Rank("b")),
            task("first").copy(rank = Rank("a")),
            task("done").copy(status = done),
            task("main", Tier.MAIN),
            task("tomorrow", planned = day(1))
        )

        assertEquals(
            listOf("first", "second"),
            tasks.openIn(Tier.SIDE, TODAY).map { it.id.value }
        )
    }

    @Test
    fun todayStartsWithWhatEarlierDaysLeft() {
        val tasks = listOf(
            task("today").copy(rank = Rank("a")),
            task("yesterday", planned = day(-1)),
            task("older", planned = day(-2)).copy(rank = Rank("z")),
            task("done", planned = day(-1)).copy(status = done),
            task("tomorrow", planned = day(1)),
            task("vault", planned = null)
        )

        assertEquals(
            listOf("older", "yesterday", "today"),
            tasks.openToday(Tier.SIDE, TODAY).map { it.id.value }
        )
    }

    @Test
    fun mainQuestIsStackedAboveTheCap() {
        val six = (1..6).map { task("$it", Tier.MAIN) }

        assertEquals(true, mainQuestIsStacked(six, TODAY, Settings()))
        assertEquals(false, mainQuestIsStacked(six.drop(1), TODAY, Settings()))
        assertEquals(false, mainQuestIsStacked(six, TODAY, Settings(mainQuestCap = 6)))
    }

    @Test
    fun theOverdueTagShowsOnlyWhereItHelps() {
        val table = listOf(
            task("a") to false,
            task("a").copy(overdue = true) to true,
            task("a").copy(dueDate = day(-1)) to true,
            task("a").copy(dueDate = TODAY) to false,
            task("a").copy(dueDate = day(-1), status = done) to false
        )
        for ((task, shows) in table) {
            assertEquals(shows, task.showsOverdue(TODAY), "$task")
        }
    }

    @Test
    fun findsWhatEarlierDaysLeftBehind() {
        val table = listOf(
            task("a", planned = day(-1)) to true,
            task("a", planned = day(-1)).copy(status = done) to false,
            task("a") to false,
            task("a", planned = null) to false
        )
        for ((task, left) in table) {
            assertEquals(left, task.isLeftFromBefore(TODAY), "$task")
        }
    }

    @Test
    fun theVaultHoldsOpenTasksWithoutADayNewestFirst() {
        val tasks = listOf(
            task("old", planned = null),
            task("new", planned = null).copy(createdAt = Instant.fromEpochSeconds(9)),
            task("done", planned = null).copy(status = done),
            task("today")
        )

        assertEquals(listOf("new", "old"), tasks.inVault().map { it.id.value })
    }

    @Test
    fun upcomingShowsSevenDaysAndEachLaterOneWithATask() {
        val tasks = listOf(
            task("side", planned = day(1)).copy(rank = Rank("a")),
            task("main", Tier.MAIN, planned = day(1)).copy(rank = Rank("z")),
            task("done", planned = day(2)).copy(status = done),
            task("last", planned = day(7)),
            task("far", planned = day(40)),
            task("near", planned = day(9)),
            task("today"),
            task("vault", planned = null)
        )

        val upcoming = tasks.upcoming(TODAY)

        assertEquals((1..7).map(::day) + day(9) + day(40), upcoming.keys.toList())
        assertEquals(listOf("main", "side"), upcoming.getValue(day(1)).map { it.id.value })
        assertEquals(emptyList(), upcoming.getValue(day(2)))
        assertEquals(listOf("last"), upcoming.getValue(day(7)).map { it.id.value })
    }

    @Test
    fun aLineTypedInTheVaultHasADayOnlyWhenItNeedsOne() {
        val table = listOf(
            "learn Kannada" to null,
            "learn Kannada 30m !" to null,
            "learn Kannada tmrw" to day(1),
            "learn Kannada 9am" to TODAY
        )
        for ((typed, planned) in table) {
            val task = parseQuickAdd(typed, TODAY).toNewTaskForVault()
            assertEquals(planned, task.plannedDate, typed)
        }
    }
}
