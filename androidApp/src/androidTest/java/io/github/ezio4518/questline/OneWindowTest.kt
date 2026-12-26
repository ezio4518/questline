package io.github.ezio4518.questline

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class OneWindowTest {
    @get:Rule(order = 0)
    val data = SampleTasks()

    @get:Rule(order = 1)
    val app = createEmptyComposeRule()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    /** Android opens a second window when the first start was not one of the launcher. */
    @Test
    fun theLauncherOpensTheSameWindowAgain() {
        ActivityScenario.launch<MainActivity>(Intent(context, MainActivity::class.java)).use {
            app.waitForText("Submit visa form")
            val fromLauncher = context.packageManager.getLaunchIntentForPackage(context.packageName)

            context.startActivity(fromLauncher)
            Thread.sleep(2_000)

            val manager = context.getSystemService(ActivityManager::class.java)
            assertEquals(listOf(1), manager.appTasks.map { it.taskInfo?.numActivities })
        }
    }
}
