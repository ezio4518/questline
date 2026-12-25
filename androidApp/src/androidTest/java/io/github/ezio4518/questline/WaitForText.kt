package io.github.ezio4518.questline

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithText

private const val WAIT_MS = 5_000L

/** The database answers on another thread, and the test rule waits only for the screen. */
fun ComposeTestRule.waitForText(text: String) {
    waitUntil(WAIT_MS) { onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
    onNodeWithText(text).assertIsDisplayed()
}
