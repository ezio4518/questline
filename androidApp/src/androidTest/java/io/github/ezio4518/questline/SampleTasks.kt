package io.github.ezio4518.questline

import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.data.TaskRepository
import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.Intro
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.SaveTask
import io.github.ezio4518.questline.core.rules.parseQuickAdd
import io.github.ezio4518.questline.core.rules.toNewTask
import kotlin.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.rules.ExternalResource
import org.koin.core.context.GlobalContext

/**
 * Fills the app's own database before the screen opens: 4 Main Quest tasks with 1 of them done, and
 * a Bonus Quest. The settings are the default ones.
 *
 * @param isNewUser no tasks, and the pages of the first start.
 */
class SampleTasks(private val isNewUser: Boolean = false) : ExternalResource() {
    private val quests: Quests get() = GlobalContext.get().get()

    override fun before() = runBlocking {
        GlobalContext.get().get<SettingsRepository>().update {
            AppSettings(intro = if (isNewUser) Intro.UNKNOWN else Intro.DONE)
        }
        for (task in quests.snapshots.first().state.tasks) quests.send(Command.Delete(task.id))
        quests.send(Command.OpenApp)
        if (isNewUser) return@runBlocking
        for (title in listOf(
            "Submit visa form 9am",
            "Plan the week",
            "Gym",
            "Pay the bill"
        )) {
            add(title)
        }
        quests.send(Command.Complete(taskOf("Pay the bill").id))
        add("Order protein ?")
    }

    private suspend fun add(typed: String) {
        val today = quests.snapshots.first().now.today
        val mark = if (typed.endsWith("?")) "" else " !"
        quests.send(Command.Add(parseQuickAdd(typed + mark, today).toNewTask()))
    }

    /** A real task gets there only over two nights. */
    fun changeTo(title: String, change: Task.() -> Task) = runBlocking {
        val task = taskOf(title).change()
        GlobalContext.get().get<TaskRepository>().save(listOf(SaveTask(task)), Clock.System.now())
    }

    private suspend fun taskOf(title: String) =
        quests.snapshots.first().state.tasks.single { it.title == title }
}
