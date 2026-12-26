package io.github.ezio4518.questline.logging

private const val MAX_CAUSES = 10

/** What went wrong and where, without the messages, because those can repeat a task title. */
internal fun Throwable.stackWithoutMessages(): String =
    causes().joinToString("\nCaused by: ") { cause ->
        (listOf(cause.javaClass.name) + cause.stackTrace.map { "    at $it" }).joinToString("\n")
    }

/** The same for a report that needs a [Throwable]. Its message is only the type. */
internal fun Throwable.withoutMessages(): Throwable =
    causes().toList().foldRight(null as Throwable?) { crash, cause ->
        CrashWithoutMessage(crash.javaClass.name, cause).apply { stackTrace = crash.stackTrace }
    } ?: this

private class CrashWithoutMessage(type: String, cause: Throwable?) : Exception(type, cause)

private fun Throwable.causes(): Sequence<Throwable> =
    generateSequence(this) { it.cause }.take(MAX_CAUSES)
