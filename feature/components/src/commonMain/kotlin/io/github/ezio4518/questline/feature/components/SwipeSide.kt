package io.github.ezio4518.questline.feature.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** What shows below a row while a finger pulls it to one side. */
internal class SwipeSide(
    val icon: ImageVector,
    val tint: Color,
    val background: Color,
    val onSwipe: () -> Unit
)
