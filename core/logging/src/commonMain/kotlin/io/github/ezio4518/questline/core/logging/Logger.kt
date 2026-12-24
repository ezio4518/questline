package io.github.ezio4518.questline.core.logging

/** Port for diagnostics. Shared code logs through it, and each app supplies the implementation. */
interface Logger {
    fun log(entry: LogEntry)
}

enum class LogLevel { DEBUG, INFO, WARN, ERROR }

/**
 * One log line. Only [debug], [info], [warn] and [error] can make one, so the limits of [LogFields]
 * always apply.
 *
 * @property cause its message can hold user text, as when a database repeats the row it refused. An
 * implementation must leave the message out and keep only the type and the stack.
 */
class LogEntry internal constructor(
    val level: LogLevel,
    val event: String,
    val fields: Map<String, String>,
    val cause: Throwable?
) {
    /** The event and its fields, such as `TASK_PUSHED PUSH_COUNT=2`. */
    val text: String
        get() = (listOf(event) + fields.map { (name, value) -> "$name=$value" }).joinToString(" ")
}

/**
 * Logs [event], which is an enum and not text, so a task title can't be written into it. Each
 * module lists its own events. Anything that varies goes in [fields].
 */
fun Logger.debug(event: Enum<*>, fields: LogFields.() -> Unit = {}) =
    write(LogLevel.DEBUG, event, null, fields)

/** @see debug */
fun Logger.info(event: Enum<*>, fields: LogFields.() -> Unit = {}) =
    write(LogLevel.INFO, event, null, fields)

/** @see debug */
fun Logger.warn(event: Enum<*>, cause: Throwable? = null, fields: LogFields.() -> Unit = {}) =
    write(LogLevel.WARN, event, cause, fields)

/** @see debug */
fun Logger.error(event: Enum<*>, cause: Throwable? = null, fields: LogFields.() -> Unit = {}) =
    write(LogLevel.ERROR, event, cause, fields)

private fun Logger.write(
    level: LogLevel,
    event: Enum<*>,
    cause: Throwable?,
    fields: LogFields.() -> Unit
) = log(LogEntry(level, event.name, LogFields().apply(fields).toMap(), cause))
