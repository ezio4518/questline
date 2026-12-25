package io.github.ezio4518.questline

import android.content.pm.ActivityInfo
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.test.platform.app.InstrumentationRegistry

private const val WAIT_MS = 5_000L
private const val STEP_MS = 50L

/**
 * Waits for the new activity before anything else asks Compose to wait. Compose could still pick
 * the old screen, and a frame of a screen that is gone never comes, so the test would hang.
 */
fun AndroidComposeTestRule<*, out ComponentActivity>.turnThePhone() {
    waitForIdle()
    val old = activity
    old.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
    val end = SystemClock.uptimeMillis() + WAIT_MS
    while (!old.isDestroyed) {
        check(SystemClock.uptimeMillis() < end) { "The phone didn't turn" }
        SystemClock.sleep(STEP_MS)
    }
    InstrumentationRegistry.getInstrumentation().waitForIdleSync()
    waitForIdle()
}
