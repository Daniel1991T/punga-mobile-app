package com.danieltifui.punga.domain.model

import java.math.BigDecimal

// Sumă de bani ținută în subunități (bani), nu în Double,
// ca să evităm erorile de rotunjire (0.1 + 0.2 != 0.3 la Double).
data class Money(
    val minorUnits: Long,
    val currency: String = "RON"
) : Comparable<Money> {

    operator fun plus(other: Money): Money {
        requireSameCurrency(other)
        return copy(minorUnits = minorUnits + other.minorUnits)
    }

    operator fun minus(other: Money): Money {
        requireSameCurrency(other)
        return copy(minorUnits = minorUnits - other.minorUnits)
    }

    operator fun unaryMinus(): Money = copy(minorUnits = -minorUnits)

    override fun compareTo(other: Money): Int {
        requireSameCurrency(other)
        return minorUnits.compareTo(other.minorUnits)
    }

    // Formatul românesc, fără monedă: 5487_73 bani -> "5.487,73"
    fun format(): String {
        val absolute = kotlin.math.abs(minorUnits)
        val whole = (absolute / 100).toString()
            .reversed().chunked(3).joinToString(".").reversed()
        val fraction = (absolute % 100).toString().padStart(2, '0')
        val sign = if (minorUnits < 0) "-" else ""
        return "$sign$whole,$fraction"
    }

    private fun requireSameCurrency(other: Money) {
        require(currency == other.currency) {
            "Monede diferite: $currency și ${other.currency}"
        }
    }

    companion object {
        // Citește o sumă în format românesc: "4.406,00" -> 440600 bani.
        // Aruncă excepție dacă textul nu e un număr valid sau are mai mult de 2 zecimale.
        fun parseRomanian(text: String, currency: String = "RON"): Money {
            val normalized = text.trim().replace(".", "").replace(",", ".")
            val minor = BigDecimal(normalized).movePointRight(2).longValueExact()
            return Money(minor, currency)
        }
    }
}