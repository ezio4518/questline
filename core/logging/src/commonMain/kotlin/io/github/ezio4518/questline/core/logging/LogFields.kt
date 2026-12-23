package io.github.ezio4518.questline.core.logging

/**
 * The values on a log line. There is no overload for text on purpose: task titles, notes and
 * calendar content must never reach a log, so passing a String here does not compile.
 */
class LogFields internal constructor() {
    private val values = linkedMapOf<String, String>()

    fun put(name: String, value: Int) {
        values[name] = value.toString()
    }

    fun put(name: String, value: Long) {
        values[name] = value.toString()
    }

    fun put(name: String, value: Boolean) {
        values[name] = value.toString()
    }

    fun put(name: String, value: Enum<*>) {
        values[name] = value.name
    }

    internal fun toMap(): Map<String, String> = values.toMap()
}
