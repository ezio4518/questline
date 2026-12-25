package io.github.ezio4518.questline.feature.components

import androidx.compose.runtime.Immutable

/** The open tasks below one heading, from top to bottom. [key] is a tier or a day. */
@Immutable
data class Section<K>(val key: K, val tasks: List<TaskRowState>) {
    /** The key of the heading in the list on the screen. */
    internal val headingKey: String get() = key.toString()
}

/** Where a task is: in the section [key], below the task [below], or on top when that is null. */
internal data class Spot<K>(val key: K, val below: TaskRowState?)

internal fun <K> List<Section<K>>.spotOf(taskKey: Any): Spot<K>? = firstNotNullOfOrNull { section ->
    val index = section.tasks.indexOfFirst { it.id.value == taskKey }
    if (index < 0) null else Spot(section.key, section.tasks.getOrNull(index - 1))
}

/**
 * The sections after the task [from] took the place of [to], which is another task or a heading.
 * Past a heading, the task is in the next section. Nothing goes above the first heading.
 */
internal fun <K> List<Section<K>>.moved(from: Any, to: Any): List<Section<K>> {
    val tasks = flatMap { it.tasks }.associateBy<TaskRowState, Any> { it.id.value }
    val lines: List<Any> = flatMap { section ->
        listOf(section.headingKey) + section.tasks.map { it.id.value }
    }
    val target = lines.indexOf(to)
    if (target < 1 || from !in tasks) return this

    val order = lines.toMutableList().apply {
        remove(from)
        add(target, from)
    }
    val headings = map { order.indexOf(it.headingKey) } + order.size
    return mapIndexed { index, section ->
        val inside = order.subList(headings[index] + 1, headings[index + 1])
        section.copy(tasks = inside.map(tasks::getValue))
    }
}
