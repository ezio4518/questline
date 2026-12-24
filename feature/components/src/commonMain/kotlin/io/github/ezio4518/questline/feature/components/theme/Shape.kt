package io.github.ezio4518.questline.feature.components.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Rows have 12 dp corners and cards 16 dp. Chips are fully round and use CircleShape. */
internal val QuestlineShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp)
)
