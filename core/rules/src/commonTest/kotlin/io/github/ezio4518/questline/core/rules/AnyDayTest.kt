package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.ChecklistItem
import io.github.ezio4518.questline.core.model.ChecklistItemId
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Plays random weeks and checks what must hold on every one of them. */
class AnyDayTest {
    private val texts = listOf("a", "a !", "a ?", "a tmrw", "a fri !", "a every day", "a every mon")

    @Test
    fun whateverTheUserDoesTheRulesHold() {
        repeat(200) { seed ->
            val random = Random(seed)
            var state = State()
            var offset = 0
            repeat(60) { step ->
                if (random.nextInt(4) == 0) offset += random.nextInt(1, 4)
                val command = randomCommand(random, state, offset)
                // Ids must differ between steps, as real ones do.
                val now = context(offset).now
                var ids = 0
                val context = RuleContext(now) { "$step-${++ids}" }

                val effects = decide(state, command, context)
                val next = state.after(effects)

                val label = "seed $seed, step $step, $command"
                checkRanks(next, label)
                checkCounts(state, next, label)
                checkSeries(next, label)
                checkChecklists(next, label)
                checkUndo(state, command, effects, label)
                checkDay(next, command, context, label)
                state = next
            }
        }
    }

    private fun randomCommand(random: Random, state: State, offset: Int): Command {
        val id = state.tasks.randomOrNull(random)?.id
        val new = Command.Add(parseQuickAdd(texts.random(random), day(offset)).toNewTask())
        if (id == null) return new
        val item = state.checklist.randomOrNull(random)?.id ?: ChecklistItemId("none")
        return listOf(
            new,
            Command.StartDay,
            Command.OpenApp,
            Command.Complete(id),
            Command.Reopen(id),
            Command.Push(id, confirmed = random.nextBoolean()),
            Command.PickDate(id, day(offset + random.nextInt(3))),
            Command.SendToVault(id),
            Command.DoItToday(id),
            Command.LetGo(id),
            Command.Move(id, Tier.entries.random(random), state.tasks.random(random).id),
            Command.Edit(id) { TaskDetails("b", estimateMin = 30) },
            Command.AddItem(id, "c"),
            Command.TickItem(item, done = random.nextBoolean()),
            Command.RemoveItem(item),
            Command.Duplicate(id),
            Command.Delete(id)
        ).random(random)
    }

    private fun checkRanks(state: State, label: String) {
        // The Vault shows the newest first, so ranks mean nothing there.
        val planned = state.tasks.filter { it.plannedDate != null }
        for ((list, tasks) in planned.groupBy { it.plannedDate to it.tier }) {
            val open = tasks.filter { it.status == TaskStatus.Open }
            assertEquals(open.size, open.distinctBy { it.rank }.size, "$label, ranks of $list")
        }
    }

    private fun checkCounts(before: State, after: State, label: String) {
        for (task in after.tasks) {
            val old = before.find(task.id)?.pushCount ?: 0
            assertTrue(task.pushCount <= old + 1, "$label, $task climbed twice")
            assertTrue(task.repeatRule == null || task.pushCount == 0, "$label, $task repeats")
        }
    }

    private fun checkSeries(state: State, label: String) {
        val open = state.tasks.filter { it.status == TaskStatus.Open && it.repeatRule != null }
        val series = open.groupBy { task ->
            generateSequence(task) { it.repeatOf?.let(state::find) }.last().id
        }
        for ((first, tasks) in series) {
            assertEquals(1, tasks.size, "$label, series of $first")
        }
    }

    private fun checkChecklists(state: State, label: String) {
        for ((id, items) in state.checklist.groupBy { it.taskId }) {
            assertTrue(state.find(id) != null, "$label, items without a task")
            assertTrue(items.size <= ChecklistItem.MAX_PER_TASK, "$label, too many items")
        }
    }

    private fun checkUndo(before: State, command: Command, effects: List<Effect>, label: String) {
        if (command == Command.StartDay || command == Command.OpenApp) return
        val undone = before.after(effects).after(undo(before, effects))
        assertEquals(before.tasks.toSet(), undone.tasks.toSet(), label)
        assertEquals(before.pushes, undone.pushes, label)
        assertEquals(before.day, undone.day, label)
        assertEquals(before.checklist.toSet(), undone.checklist.toSet(), label)
    }

    private fun checkDay(state: State, command: Command, context: RuleContext, label: String) {
        if (command != Command.OpenApp) return
        assertEquals(emptyList(), decide(state, Command.OpenApp, context), "$label, ran twice")
        assertTrue(state.tasks.none { it.isLeftFromBefore(context.now.today) }, label)
    }
}
