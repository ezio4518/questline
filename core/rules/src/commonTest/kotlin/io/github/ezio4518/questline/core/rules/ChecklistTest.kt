package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.ChecklistItemId
import io.github.ezio4518.questline.core.model.RepeatRule
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.DayOfWeek

class ChecklistTest {
    private val a = TaskId("a")
    private var step = 0

    private fun State.run(command: Command): State = after(decide(this, command, stepContext()))

    /** Every step gets its own ids, as real ones are. */
    private fun stepContext(): RuleContext {
        step++
        var ids = 0
        return RuleContext(context().now) { "$step-${++ids}" }
    }

    private fun State.titles(id: TaskId) = checklist.of(id).map { it.title }

    private fun withItems(count: Int, state: State = State(listOf(task("a")))) =
        (1..count).fold(state) { next, number -> next.run(Command.AddItem(a, "item $number")) }

    @Test
    fun itemsStayInTheOrderTheyWereAdded() {
        assertEquals(listOf("item 1", "item 2", "item 3"), withItems(3).titles(a))
    }

    @Test
    fun aTaskHasAtMost20Items() {
        val full = withItems(20)
        assertEquals(20, full.checklist.size)

        assertEquals(
            listOf<Effect>(Refuse(Refusal.CHECKLIST_FULL)),
            decide(full, Command.AddItem(a, "item 21"), stepContext())
        )

        val oneLess = full.run(Command.RemoveItem(full.checklist.first().id))
        assertEquals(20, oneLess.run(Command.AddItem(a, "again")).checklist.size)
    }

    @Test
    fun theLimitIsForEachTask() {
        val state = withItems(20, State(listOf(task("a"), task("b"))))

        assertEquals(21, state.run(Command.AddItem(TaskId("b"), "first")).checklist.size)
    }

    @Test
    fun anItemNeedsATitle() {
        assertEquals(
            listOf<Effect>(Refuse(Refusal.TITLE_BLANK)),
            decide(withItems(0), Command.AddItem(a, " "), stepContext())
        )
    }

    @Test
    fun anItemCanBeTickedAndUnticked() {
        val state = withItems(1)
        val id = state.checklist.single().id

        val ticked = state.run(Command.TickItem(id, done = true))
        assertEquals(true, ticked.checklist.single().done)
        assertEquals(false, ticked.run(Command.TickItem(id, false)).checklist.single().done)
    }

    @Test
    fun aMissingItemOrAClosedTaskChangesNothing() {
        val gone = Command.TickItem(ChecklistItemId("gone"), done = true)
        assertEquals(emptyList(), decide(withItems(1), gone, stepContext()))

        val done = withItems(1).run(Command.Complete(a))
        val tick = Command.TickItem(done.checklist.single().id, done = true)
        assertEquals(emptyList(), decide(done, tick, stepContext()))
    }

    @Test
    fun workOnTheChecklistKeepsABonusTaskOutOfTheVault() {
        val quiet = State(listOf(task("a", Tier.BONUS).copy(untouchedDays = 2)))

        val worked = quiet.run(Command.AddItem(a, "item"))
        assertEquals(0, worked.task("a").untouchedDays)
    }

    @Test
    fun aDuplicateAndTheNextRepeatGetAFreshChecklist() {
        val daily = task("a").copy(repeatRule = RepeatRule(DayOfWeek.entries.toSet()))
        val two = withItems(2, State(listOf(daily)))
        val ticked = two.run(Command.TickItem(two.checklist.first().id, done = true))

        for (command in listOf(Command.Duplicate(a), Command.Complete(a))) {
            val state = ticked.run(command)
            val copy = state.tasks.single { it.id != a }

            assertEquals(TaskStatus.Open, copy.status)
            assertEquals(listOf("item 1", "item 2"), state.titles(copy.id), "$command")
            assertEquals(listOf(false, false), state.checklist.of(copy.id).map { it.done })
            assertEquals(4, state.checklist.distinctBy { it.id }.size)
        }
    }

    @Test
    fun aDeletedTaskTakesItsChecklistAlong() {
        val state = withItems(2)
        assertEquals(emptyList(), state.run(Command.Delete(a)).checklist)

        val daily = task("a").copy(repeatRule = RepeatRule(DayOfWeek.entries.toSet()))
        val reopened = withItems(2, State(listOf(daily)))
            .run(Command.Complete(a)).run(Command.Reopen(a))
        assertEquals(listOf(a, a), reopened.checklist.map { it.taskId })
    }
}
