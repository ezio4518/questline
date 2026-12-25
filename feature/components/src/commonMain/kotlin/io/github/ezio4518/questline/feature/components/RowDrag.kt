package io.github.ezio4518.questline.feature.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier

/** @property handle takes the finger that holds the row. */
@Immutable
class RowDrag(val handle: Modifier, val isLifted: Boolean)
