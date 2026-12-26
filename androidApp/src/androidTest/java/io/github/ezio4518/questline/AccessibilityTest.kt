package io.github.ezio4518.questline

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.model.ThemeMode
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.core.context.GlobalContext

/** The pages of the first start have theirs in [IntroFlowTest]. */
class AccessibilityTest {
    @get:Rule(order = 0)
    val data = SampleTasks()

    @get:Rule(order = 1)
    val app = createAndroidComposeRule<MainActivity>()

    @Before
    fun start() {
        app.waitForText("Submit visa form")
        app.enableStrictChecks()
    }

    private fun open(tab: String) = app.onNode(hasText(tab) and hasClickAction()).performClick()

    private fun checkAllTabs() {
        app.checkAccessibility()
        open("Upcoming")
        app.waitForText("The next 7 days and later. Hold a task to drag it.")
        app.checkAccessibility()
        open("The Vault")
        app.checkAccessibility()
        open("Settings")
        app.waitForText("Behaviour")
        app.checkAccessibility()
        for (row in listOf("Push escalation", "Theme", "Export everything")) {
            app.onNodeWithText(row).performScrollTo()
            app.checkAccessibility()
        }
    }

    /** Questline's own colours, because the ones of the wallpaper are different on every phone. */
    private fun use(theme: ThemeMode) = runBlocking {
        GlobalContext.get().get<SettingsRepository>()
            .update { it.copy(theme = theme, wallpaperColors = false) }
        app.waitForIdle()
    }

    @Test
    fun theTabsInTheDark() {
        use(ThemeMode.DARK)
        checkAllTabs()
    }

    @Test
    fun theTabsInTheLight() {
        use(ThemeMode.LIGHT)
        checkAllTabs()
    }

    @Test
    fun theDetailsOfATask() {
        use(ThemeMode.DARK)
        app.onNodeWithText("Submit visa form").performClick()
        app.waitForText("Notes")
        app.checkAccessibility()
    }
}
