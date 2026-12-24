package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.PushEvent
import io.github.ezio4518.questline.core.model.PushEventId
import io.github.ezio4518.questline.core.model.Rank
import io.github.ezio4518.questline.core.model.RepeatRule
import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.Tier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.datetime.DayOfWeek

class PushLadderTest {
    private val side = task("side")

    /** The push table of the product spec, section 5. */
    @Test
    fun eachPushClimbsOneStep() {
        data class Row(
            val before: Int,
            val tier: Tier,
            val after: Int,
            val tierAfter: Tier,
            val moves: Boolean
        )

        val table = listOf(
            Row(0, Tier.SIDE, 1, Tier.SIDE, moves = true),
            Row(1, Tier.SIDE, 2, Tier.MAIN, moves = true),
            Row(0, Tier.MAIN, 1, Tier.MAIN, moves = true),
            Row(1, Tier.MAIN, 2, Tier.MAIN, moves = true),
            Row(2, Tier.MAIN, 3, Tier.MAIN, moves = false),
            Row(2, Tier.SIDE, 3, Tier.SIDE, moves = false)
        )
        for (row in table) {
            val task = side.copy(tier = row.tier, pushCount = row.before)
            val state = State(listOf(task))
            val effects = push(task, confirmed = true, state, context())
            val pushed = state.after(effects).task("side")

            assertEquals(row.after, pushed.pushCount, "$row")
            assertEquals(row.tierAfter, pushed.tier, "$row")
            assertEquals(if (row.moves) day(1) else TODAY, pushed.plannedDate, "$row")
            assertEquals(!row.moves, pushed.needsDecision, "$row")
            assertEquals(!row.moves, AskFinalBoss(task.id) in effects, "$row")
        }
    }

    @Test
    fun aPushLandsOnTopOfTomorrow() {
        val waiting = task("waiting", planned = day(1))
        val waitingMain = task("waitingMain", Tier.MAIN, day(1))
        val once = task("once").copy(pushCount = 1)
        var state = State(listOf(side, waiting, waitingMain, once))

        state = state.after(push(side, confirmed = false, state, context()))
        state = state.after(push(once, confirmed = false, state, context()))

        assertEquals(listOf("side", "waiting"), state.ids(Tier.SIDE, day(1)))
        assertEquals(listOf("once", "waitingMain"), state.ids(Tier.MAIN, day(1)))
    }

    @Test
    fun aMainQuestPushIsConfirmedFirstAndThenOverdue() {
        val main = task("main", Tier.MAIN)
        val state = State(listOf(main))

        assertEquals(
            listOf<Effect>(AskToConfirmPush(main.id)),
            push(main, confirmed = false, state, context())
        )
        val pushed = state.after(push(main, confirmed = true, state, context())).task("main")
        assertTrue(pushed.overdue)
        assertEquals(1, pushed.pushCount)
    }

    @Test
    fun finalBossComesBeforeTheConfirmSheet() {
        val main = task("main", Tier.MAIN).copy(pushCount = 2)

        val effects = push(main, confirmed = false, State(listOf(main)), context())

        assertEquals(listOf<Effect>(AskFinalBoss(main.id)), effects.filterIsInstance<Effect.Show>())
    }

    @Test
    fun aSideQuestIsNotOverdue() {
        val state = State(listOf(side))

        assertFalse(state.after(push(side, false, state, context())).task("side").overdue)
    }

    @Test
    fun aPushIsKeptInTheHistory() {
        val effects = push(side, confirmed = false, State(listOf(side)), context())

        assertEquals(
            AddPush(
                PushEvent(
                    id = PushEventId("new-0-1"),
                    taskId = TaskId("side"),
                    at = context().now.instant,
                    fromDate = TODAY,
                    toDate = day(1),
                    auto = false
                )
            ),
            effects.filterIsInstance<AddPush>().single()
        )
    }

    @Test
    fun bonusAndRepeatingTasksMoveQuietly() {
        val bonus = task("bonus", Tier.BONUS).copy(pushCount = 2, untouchedDays = 2)
        val daily = side.copy(repeatRule = RepeatRule(DayOfWeek.entries.toSet()))
        for (task in listOf(bonus, daily)) {
            val state = State(listOf(task))
            val effects = push(task, confirmed = false, state, context())
            val pushed = state.after(effects).tasks.single()

            assertEquals(day(1), pushed.plannedDate)
            assertEquals(task.pushCount, pushed.pushCount)
            assertEquals(task.tier, pushed.tier)
            assertEquals(0, pushed.untouchedDays)
            assertEquals(1, effects.size, "only the task changes")
        }
    }

    @Test
    fun escalationCanBeSwitchedOff() {
        val twice = side.copy(pushCount = 2, rank = Rank("a"))
        val state = State(listOf(twice), settings = Settings(escalation = false))

        val pushed = state.after(push(twice, confirmed = false, state, context())).task("side")

        assertEquals(2, pushed.pushCount)
        assertEquals(Tier.SIDE, pushed.tier)
        assertEquals(day(1), pushed.plannedDate)
    }

    @Test
    fun onlyTodaysTasksCanBePushed() {
        for (planned in listOf(null, day(1))) {
            val task = task("task", planned = planned)
            assertEquals(emptyList(), push(task, true, State(listOf(task)), context()))
        }
    }
}
