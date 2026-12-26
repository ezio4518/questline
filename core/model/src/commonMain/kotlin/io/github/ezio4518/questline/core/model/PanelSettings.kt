package io.github.ezio4518.questline.core.model

/**
 * @property isOn off until the user asks for it, because it needs a permission first.
 * @property isOffered whether Today tells a user who has it off that there is one. It ends with the
 * first answer.
 */
data class PanelSettings(
    val isOn: Boolean = false,
    val handle: HandleSettings = HandleSettings(),
    val hideWithKeyboard: Boolean = true,
    val hideInFullScreen: Boolean = true,
    val isOffered: Boolean = true
) {
    /** The user knows about the panel from now on, whatever the answer is. */
    fun answered(isOn: Boolean): PanelSettings = copy(isOn = isOn, isOffered = false)
}

/**
 * The strip at the edge that the panel is pulled out by. The sizes are in dp.
 *
 * @property position how far down, in percent of the screen.
 * @property touchWidth the part that feels the finger, and [visibleWidth] the part that is drawn.
 * @property opacity in percent.
 */
data class HandleSettings(
    val side: PanelSide = PanelSide.RIGHT,
    val position: Int = 40,
    val length: Int = 120,
    val touchWidth: Int = 20,
    val visibleWidth: Int = 4,
    val opacity: Int = 50,
    val color: HandleColor = HandleColor.ACCENT
) {
    companion object {
        /** Above and below are the gestures of the system. */
        val POSITIONS = 15..85
        val LENGTHS = 60..200
        val TOUCH_WIDTHS = 12..32
        val VISIBLE_WIDTHS = 2..8
        val OPACITIES = 10..100
    }
}

enum class PanelSide { LEFT, RIGHT }

enum class HandleColor { ACCENT, WHITE, GREY }
