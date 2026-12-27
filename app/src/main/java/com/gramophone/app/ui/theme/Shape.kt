package com.gramophone.app.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Circular Gramophone shape scale from design/DESIGN.md:
 * - sm: 12.dp
 * - DEFAULT / lg: 24.dp (multi-line cards & containers)
 * - md / xl / full: 9999.dp / CircleShape (pills, buttons, chips, platters)
 */
val GramophoneShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = CircleShape,
)

val PillShape = CircleShape
