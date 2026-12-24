package io.github.ezio4518.questline.logging

private const val MAX_CAUSES = 10

/** What went wrong and where, without the messages, because those can repeat a task title. */
internal fun Throwable.stackWithoutMessages(): String =
    generateSequence(this) { it.cause }.take(MAX_CAUSES).joinToString("\nCaused by: ") { cause ->
        (listOf(cause.javaClass.name) + cause.stackTrace.map { "    at $it" }).joinToString("\n")
    }
