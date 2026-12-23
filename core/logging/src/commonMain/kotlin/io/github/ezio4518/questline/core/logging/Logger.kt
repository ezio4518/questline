package io.github.ezio4518.questline.core.logging

/** Port for diagnostics. Shared code logs through it, and each app supplies the implementation. */
interface Logger {
    fun log(entry: LogEntry)
}

enum class LogLevel { DEBUG, INFO, WARN, ERROR }

/**
 * One log line. Only [debug], [info], [warn] and [error] can make one, so the limits of [LogFields]
 * always apply.
 */
class LogEntry internal constructor(
    val level: LogLevel,
    val tag: String,
    val message: String,
    val fields: Map<String, String>,
    val cause: Throwable?
) {
    /** The message and its fields, such as `Task pushed pushCount=2`. */
    val text: String
        get() = (listOf(message) + fields.map { (name, value) -> "$name=$value" }).joinToString(" ")
}

/** [message] is fixed wording. Anything that varies goes in [fields], never into the message. */
fun Logger.debug(tag: String, message: String, fields: LogFields.() -> Unit = {}) =
    write(LogLevel.DEBUG, tag, message, null, fields)

/** @see debug */
fun Logger.info(tag: String, message: String, fields: LogFields.() -> Unit = {}) =
    write(LogLevel.INFO, tag, message, null, fields)

/** @see debug */
fun Logger.warn(
    tag: String,
    message: String,
    cause: Throwable? = null,
    fields: LogFields.() -> Unit = {}
) = write(LogLevel.WARN, tag, message, cause, fields)

/** @see debug */
fun Logger.error(
    tag: String,
    message: String,
    cause: Throwable? = null,
    fields: LogFields.() -> Unit = {}
) = write(LogLevel.ERROR, tag, message, cause, fields)

private fun Logger.write(
    level: LogLevel,
    tag: String,
    message: String,
    cause: Throwable?,
    fields: LogFields.() -> Unit
) = log(LogEntry(level, tag, message, LogFields().apply(fields).toMap(), cause))
