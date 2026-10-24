package com.danieltifui.punga.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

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