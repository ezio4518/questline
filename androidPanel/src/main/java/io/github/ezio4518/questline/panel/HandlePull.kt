package io.github.ezio4518.questline.panel

/**
 * What a finger on the handle means. All lengths are in pixels.
 *
 * @param slop a shorter way is only a touch.
 * @param commit from here on the panel opens when the finger lets go.
 * @param fast a throw back to the edge that is faster than this closes it again, in pixels a second.
 */
internal class HandlePull(
    private val slop: Float,
    private val commit: Float,
    private val panelWidth: Float,
    private val fast: Float
) {
    private var isPulling = false

    /** How far the panel is out after the finger went [inward] from where it came down. */
    fun opennessAt(inward: Float): Float? {
        if (inward > slop) isPulling = true
        return if (isPulling) inward / panelWidth else null
    }

    /** Null when the panel never moved. */
    fun opensAt(inward: Float, inwardSpeed: Float): Boolean? =
        if (isPulling) inward >= commit && inwardSpeed > -fast else null
}
