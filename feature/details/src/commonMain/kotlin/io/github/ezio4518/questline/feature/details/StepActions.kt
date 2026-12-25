package io.github.ezio4518.questline.feature.details

import androidx.compose.runtime.Immutable
import io.github.ezio4518.questline.core.model.ChecklistItemId

/** What the user can do to the checklist. */
@Immutable
class StepActions(
    val onAdd: (String) -> Unit,
    val onTick: (ChecklistItemId, Boolean) -> Unit,
    val onRemove: (ChecklistItemId) -> Unit
)
