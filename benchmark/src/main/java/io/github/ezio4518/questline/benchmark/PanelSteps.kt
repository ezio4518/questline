package io.github.ezio4518.questline.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until

internal const val APP = "io.github.ezio4518.questline"
private const val WAIT_MS = 5_000L

/** Every later start waits this long for pages that don't come any more. */
private const val INTRO_WAIT_MS = 1_000L
private const val SWIPE_STEPS = 15

/** The panel is off in a new app, so this turns it on the way a user does. */
internal fun MacrobenchmarkScope.turnPanelOn() {
    device.executeShellCommand("appops set $APP SYSTEM_ALERT_WINDOW allow")
    startActivityAndWait()
    leaveIntro()
    if (!device.hasObject(HANDLE)) {
        device.wait(Until.findObject(By.text("Settings")), WAIT_MS).click()
        // Today has a list too, which is still there while the tabs change.
        device.wait(Until.hasObject(By.text("Behaviour")), WAIT_MS)
        val list = device.findObject(By.scrollable(true))
        val switch = checkNotNull(list.scrollUntil(Direction.DOWN, Until.findObject(SWITCH)))
        switch.click()
        check(device.wait(Until.hasObject(HANDLE), WAIT_MS))
    }
    device.pressHome()
}

/** The pages of the first start, without an account. */
private fun MacrobenchmarkScope.leaveIntro() {
    val start = device.wait(Until.findObject(By.text("Start without an account")), INTRO_WAIT_MS)
    start?.click() ?: return
    for (button in listOf("Skip", "Next", "Next", "Skip")) {
        device.wait(Until.findObject(By.text(button).enabled(true)), WAIT_MS).click()
        device.waitForIdle()
    }
}

/** With the finger on the handle, as a user does it. */
internal fun MacrobenchmarkScope.pullPanelOut() {
    val handle = device.wait(Until.findObject(HANDLE), WAIT_MS).visibleCenter
    device.swipe(handle.x, handle.y, device.displayWidth / 2, handle.y, SWIPE_STEPS)
    check(device.wait(Until.hasObject(ADD), WAIT_MS))
}

internal fun MacrobenchmarkScope.closePanel() {
    device.pressBack()
    device.wait(Until.gone(ADD), WAIT_MS)
}

private val HANDLE = By.pkg(APP).desc("Open the edge panel")
private val SWITCH = By.textStartsWith("Your day beside")
private val ADD = By.pkg(APP).text("Add a quest…")
