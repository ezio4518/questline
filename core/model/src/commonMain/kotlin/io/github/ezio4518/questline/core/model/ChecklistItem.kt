package io.github.ezio4518.questline.core.model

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
}
