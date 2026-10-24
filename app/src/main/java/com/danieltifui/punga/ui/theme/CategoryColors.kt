package com.danieltifui.punga.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

@Composable
fun categoryColor(category: String): Color {
    val c = LocalPunga.current
    return when (category) {
        "Mobilă" -> c.cat01
        "Abonamente și servicii digitale" -> c.cat02
        "Magazine locale" -> c.cat03
        "Transferuri Revolut" -> c.cat04
        "Combustibil" -> c.cat05
        "Utilități și telecom" -> c.cat06
        "Clinică" -> c.cat07
        "Restaurant" -> c.cat08
        "PayU.ro (comerciant neclar)" -> c.cat09
        "Haine și sport" -> c.cat10
        else -> c.catOther
    }
}

// onCat din design: iconița de pe avatarul umplut cu culoarea categoriei
@Composable
fun onCatColor(): Color =
    if (MaterialTheme.colorScheme.background.luminance() > 0.5f) Color(0xFFFFFDF8) else Color(0xFF0F1615)