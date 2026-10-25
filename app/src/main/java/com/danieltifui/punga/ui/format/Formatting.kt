package com.danieltifui.punga.ui.format

import com.danieltifui.punga.domain.model.Money
import java.util.Locale

private val ro: Locale = Locale.forLanguageTag("ro-RO")

// Cu semn explicit: "+1.418,27" sau "−142,10" (cu minus tipografic U+2212, nu cratimă).
fun Money.formatSigned(): String =
    if (minorUnits < 0) "\u2212${Money(-minorUnits, currency).format()}" else "+${format()}"

// Procent cu virgulă: "17,8%"
fun percentText(percent: Double): String = String.format(ro, "%.1f%%", percent)

// Acord corect în română: 1 tranzacție, 2–19 tranzacții, 20+ de tranzacții
fun transactionsText(n: Int): String {
    val r = n % 100
    return when {
        n == 1 -> "o tranzacție"
        r == 0 || r >= 20 -> "$n de tranzacții"
        else -> "$n tranzacții"
    }
}

fun rulesText(n: Int): String {
    val r = n % 100
    return when {
        n == 1 -> "1 regulă"
        r == 0 || r >= 20 -> "$n de reguli"
        else -> "$n reguli"
    }
}

// 3,4 GB / 120 MB, cu virgulă
fun sizeText(bytes: Long): String =
    if (bytes >= 1_000_000_000L) String.format(ro, "%.1f GB", bytes / 1e9)
    else String.format(ro, "%d MB", bytes / 1_000_000L)