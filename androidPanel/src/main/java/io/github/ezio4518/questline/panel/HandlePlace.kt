package io.github.ezio4518.questline.panel

import io.github.ezio4518.questline.core.model.HandleSettings

private const val PERCENT = 100f

/** Somebody who finds the handle by touch, with TalkBack, needs all the room that it can have. */
internal fun touchWidth(setting: Int, isFoundByTouch: Boolean): Int =
    if (isFoundByTouch) HandleSettings.TOUCH_WIDTHS.last else setting

/**
 * The top of the handle on a screen that is [screen] high. The whole handle stays inside the range
 * of [HandleSettings.POSITIONS], so each place of the slider moves it.
 */
internal fun handleTop(screen: Int, length: Int, position: Int): Int {
    val range = HandleSettings.POSITIONS
    val top = screen * range.first / PERCENT
    val room = (screen * range.last / PERCENT - top - length).coerceAtLeast(0f)
    val part = (position - range.first).toFloat() / (range.last - range.first)
    return (top + room * part).toInt()
}
