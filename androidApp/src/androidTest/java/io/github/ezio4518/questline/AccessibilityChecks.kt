package io.github.ezio4518.questline

import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResult.AccessibilityCheckResultType
import com.google.android.apps.common.testing.accessibility.framework.integrations.espresso.AccessibilityValidator

/**
 * Google's own checks: contrast, the size of what a finger hits, a name for everything that TalkBack
 * stops at, and no name twice. After this, every tap checks the screen too.
 */
internal fun ComposeTestRule.enableStrictChecks() = enableAccessibilityChecks(
    AccessibilityValidator()
        .setRunChecksFromRootView(true)
        // Without a picture of the screen, the contrast is not checked.
        .setCaptureScreenshots(true)
        .setThrowExceptionFor(AccessibilityCheckResultType.WARNING)
)

internal fun ComposeTestRule.checkAccessibility() {
    waitForIdle()
    onRoot().tryPerformAccessibilityChecks()
}
