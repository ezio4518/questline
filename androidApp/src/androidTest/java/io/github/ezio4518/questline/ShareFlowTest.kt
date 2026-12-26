package io.github.ezio4518.questline

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.Tier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.koin.core.context.GlobalContext

private const val LINK = "https://example.com/pasta"

class ShareFlowTest {
    @get:Rule(order = 0)
    val data = SampleTasks()

    @get:Rule(order = 1)
    val app = createEmptyComposeRule()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun share(subject: String?, text: String?): ActivityScenario<ShareActivity> =
        ActivityScenario.launch(
            Intent(context, ShareActivity::class.java)
                .setAction(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, subject)
                .putExtra(Intent.EXTRA_TEXT, text)
        )

    private fun tasks(): List<Task> = runBlocking {
        GlobalContext.get().get<Quests>().snapshots.first().state.tasks
    }

    @Test
    fun aSharedPageBecomesASideQuestWithItsLink() {
        share("Best pasta tomorrow!", LINK).use { window ->
            app.waitForText("Notes: $LINK")
            app.onNodeWithText("Add").performClick()

            app.waitUntil(5_000) { window.state == Lifecycle.State.DESTROYED }
            app.waitUntil(5_000) { tasks().any { it.title == "Best pasta tomorrow!" } }
            val task = tasks().single { it.title == "Best pasta tomorrow!" }
            assertEquals(LINK, task.notes)
            assertEquals(Tier.SIDE, task.tier)
        }
    }

    @Test
    fun whatTheUserTypesStillCounts() {
        share(subject = null, text = "Call the bank").use {
            app.waitForText("Call the bank")
            app.onNode(hasSetTextAction()).performTextInput(" !")
            app.onNodeWithText("Add").performClick()

            app.waitUntil(5_000) { tasks().any { it.title == "Call the bank" } }
            assertEquals(Tier.MAIN, tasks().single { it.title == "Call the bank" }.tier)
        }
    }

    @Test
    fun withoutATextTheWindowClosesAtOnce() {
        share(subject = null, text = " ").use {
            assertEquals(Lifecycle.State.DESTROYED, it.state)
        }
    }
}
