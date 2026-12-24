package io.github.ezio4518.questline.core.model

/** One small step of a task. A task has at most [MAX_PER_TASK], and the rules see to that. */
data class ChecklistItem(
    val id: ChecklistItemId,
    val taskId: TaskId,
    val title: String,
    val rank: Rank,
    val done: Boolean = false
) {
    init {
        require(title.isNotBlank()) { "A checklist title can't be blank" }
    }

    companion object {
        const val MAX_PER_TASK = 20
    }
}
