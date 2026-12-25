package io.github.ezio4518.questline

import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.parseQuickAdd
import io.github.ezio4518.questline.core.rules.toNewTask
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.rules.ExternalResource
import org.koin.core.context.GlobalContext

/**
 * Fills the app's own database before the screen opens: 4 Main Quest tasks with 1 of them done, and
 * a Bonus Quest.
 */
class SampleTasks : ExternalResource() {
    private val quests: Quests get() = GlobalContext.get().get()

    override fun before() = runBlocking {
        for (task in quests.snapshots.first().state.tasks) quests.send(Command.Delete(task.id))
        quests.send(Command.OpenApp)
        for (title in listOf(
            "Submit visa form 9am",
            "Plan the week",
            "Gym",
            "Pay the bill"
        )) {
            add(title)
        }
        quests.send(Command.Complete(idOf("Pay the bill")))
        add("Order protein ?")
    }

    private suspend fun add(typed: String) {
        val today = quests.snapshots.first().now.today
        val mark = if (typed.endsWith("?")) "" else " !"
        quests.send(Command.Add(parseQuickAdd(typed + mark, today).toNewTask()))
    }

    suspend fun idOf(title: String) =
        quests.snapshots.first().state.tasks.single { it.title == title }.id
}
