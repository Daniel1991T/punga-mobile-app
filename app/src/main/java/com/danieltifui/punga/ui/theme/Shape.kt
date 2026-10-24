package com.danieltifui.punga.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val PungaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),   // eticheta de categorie, badge AI
    small = RoundedCornerShape(8.dp),        // chips
    medium = RoundedCornerShape(12.dp),      // câmpuri, avatar
    large = RoundedCornerShape(20.dp),       // carduri
    extraLarge = RoundedCornerShape(28.dp)   // card sumar, bottom sheet
)