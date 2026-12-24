package io.github.ezio4518.questline.core.logging

/**
 * The values on a log line. There is no overload for text on purpose: task titles, notes and
 * calendar content must never reach a log, so passing a String here does not compile. A name is an
 * enum too, because a name could carry a title just as well.
 */
class LogFields internal constructor() {
    private val values = linkedMapOf<String, String>()

    fun put(name: Enum<*>, value: Int) {
        values[name.name] = value.toString()
    }

    fun put(name: Enum<*>, value: Long) {
        values[name.name] = value.toString()
    }

    fun put(name: Enum<*>, value: Boolean) {
        values[name.name] = value.toString()
    }

    fun put(name: Enum<*>, value: Enum<*>) {
        values[name.name] = value.name
    }

    internal fun toMap(): Map<String, String> = values.toMap()
}
