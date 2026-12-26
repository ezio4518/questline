package io.github.ezio4518.questline.core.words

import io.github.ezio4518.questline.core.model.HandleColor
import io.github.ezio4518.questline.core.model.PanelProblem
import io.github.ezio4518.questline.core.model.PanelSide
import io.github.ezio4518.questline.core.model.PhoneBrand

/** The texts around the edge panel. They are plain in every wording mode. */
object PanelTexts {
    const val TITLE = "Edge panel"
    const val DETAIL = "Your day beside any app. Swipe in from the edge of the screen."
    const val NOT_ALLOWED = "Your phone has to allow it first. Tap to open the setting."
    const val OPEN_PANEL = "Open the edge panel"
    const val CLOSE_PANEL = "Close the panel"
    const val OPEN_APP = "Open Questline"
    const val IS_ON = "The edge panel is on"

    const val OFFER = "Turn on the edge panel"
    const val OFFER_DETAIL = "Swipe in from the edge of the screen to see your day above any app."
    const val TURN_ON = "Turn on"
    const val NOT_NOW = "Not now"

    const val HANDLE = "Handle"
    const val SIDE = "Side"
    const val POSITION = "Position"
    const val LENGTH = "Length"
    const val TOUCH_WIDTH = "Touch width"
    const val VISIBLE_WIDTH = "Visible width"
    const val OPACITY = "Opacity"
    const val COLOR = "Colour"
    const val HIDE_WITH_KEYBOARD = "Hide while typing"
    const val HIDE_IN_FULL_SCREEN = "Hide in full-screen apps"

    const val HEALTH = "Panel health"
    const val BATTERY = "Battery"
    const val SPARED = "Not limited"
    const val LIMITED = "Limited"
    const val SPARED_DETAIL = "Your phone leaves the panel alone."

    fun problem(problem: PanelProblem): String? = when (problem) {
        PanelProblem.NOT_ALLOWED -> "The edge panel needs your permission."
        PanelProblem.STOPPED -> "Your phone stopped the edge panel."
        PanelProblem.CRASHED, PanelProblem.START_REFUSED -> null
    }

    /** Where the switch is that keeps the panel alive. The names are the ones on the phone. */
    fun batterySteps(brand: PhoneBrand): String = when (brand) {
        PhoneBrand.XIAOMI -> "Turn on Autostart, and set Battery saver to No restrictions."
        PhoneBrand.OPPO -> "Allow auto launch, and under Battery usage allow background use."
        PhoneBrand.VIVO -> "Allow Autostart, and under Battery allow high background power use."
        PhoneBrand.SAMSUNG -> "Set Battery to Unrestricted, and add it to Never sleeping apps."
        PhoneBrand.OTHER -> "Set Battery to Unrestricted, so the panel is not stopped."
    }

    fun side(side: PanelSide): String = when (side) {
        PanelSide.LEFT -> "Left"
        PanelSide.RIGHT -> "Right"
    }

    fun color(color: HandleColor): String = when (color) {
        HandleColor.ACCENT -> "Accent"
        HandleColor.WHITE -> "White"
        HandleColor.GREY -> "Grey"
    }

    fun percent(number: Int): String = "$number%"
}
