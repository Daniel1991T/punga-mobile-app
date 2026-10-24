package com.danieltifui.punga.ui.format

import com.danieltifui.punga.domain.model.Money
import java.util.Locale

private val ro: Locale = Locale.forLanguageTag("ro-RO")

// Cu semn explicit: "+1.418,27" sau "−142,10" (cu minus tipografic U+2212, nu cratimă).
fun Money.formatSigned(): String =
    if (minorUnits < 0) "\u2212${Money(-minorUnits, currency).format()}" else "+${format()}"

// Procent cu virgulă: "17,8%"
fun percentText(percent: Double): String = String.format(ro, "%.1f%%", percent)