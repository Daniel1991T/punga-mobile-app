package com.danieltifui.punga.domain.salary

import com.danieltifui.punga.domain.model.Money
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.YearMonth

enum class SplitKind { PERCENT, FIXED }

// O regulă: „Economii” 10% (value = 1000, sutimi de procent) sau „Chirie” 1.500 lei (value = 150000 bani)
data class SplitRule(
    val name: String,
    val kind: SplitKind,
    val value: Long,
    val id: Long = 0
) {
    // „10%”, „12,5%” sau „1.500,00 lei”
    val description: String
        get() = when (kind) {
            SplitKind.PERCENT -> percentText(value)
            SplitKind.FIXED -> "${Money(value).format()} lei"
        }
}

// Ce primește o categorie într-o lună
data class Allocation(
    val name: String,
    val amount: Money,
    val rule: SplitRule?,          // regula din momentul împărțirii (null = adăugată altfel)
    val edited: Boolean = false,   // ai schimbat suma de mână
    val id: Long = 0
)

data class SalaryMonth(
    val month: YearMonth,
    val income: Money,
    val allocations: List<Allocation>
) {
    val allocated: Money get() = Money(allocations.sumOf { it.amount.minorUnits })
    // Negativ = regulile cer mai mult decât salariul
    val unallocated: Money get() = income - allocated
}

// Totalul unei categorii pe mai multe luni
data class SalaryTotal(val name: String, val amount: Money, val months: Int)

object SalarySplitter {

    // Procentele se calculează din tot salariul, sumele fixe se iau ca atare.
    // Rotunjim la ban (0,5 în sus), ca suma să fie exactă.
    fun split(income: Money, rules: List<SplitRule>): List<Allocation> =
        rules.map { rule ->
            val amount = when (rule.kind) {
                SplitKind.FIXED -> rule.value
                SplitKind.PERCENT -> BigDecimal.valueOf(income.minorUnits)
                    .multiply(BigDecimal.valueOf(rule.value))
                    .divide(BigDecimal.valueOf(10_000), 0, RoundingMode.HALF_UP)
                    .toLong()
            }
            Allocation(rule.name, Money(amount), rule)
        }

    // Câte s-au strâns pe fiecare categorie, în ordinea în care apar prima dată
    fun totals(months: List<SalaryMonth>): List<SalaryTotal> =
        months.flatMap { m -> m.allocations.map { m.month to it } }
            .groupBy { it.second.name }
            .map { (name, list) ->
                SalaryTotal(
                    name = name,
                    amount = Money(list.sumOf { it.second.amount.minorUnits }),
                    months = list.map { it.first }.distinct().size
                )
            }
}

// „10%” / „12,5%” din sutimi de procent
fun percentText(hundredths: Long): String {
    val text = BigDecimal.valueOf(hundredths, 2).stripTrailingZeros().toPlainString().replace('.', ',')
    return "$text%"
}

// Ce scrie utilizatorul: „10”, „12,5”, „12.5” → sutimi de procent; null = nu e un procent valid (0–100)
fun parsePercent(text: String): Long? {
    val normalized = text.trim().removeSuffix("%").trim().replace(',', '.')
    val value = normalized.toBigDecimalOrNull() ?: return null
    if (value.scale() > 2 || value <= BigDecimal.ZERO || value > BigDecimal(100)) return null
    return value.movePointRight(2).toLong()
}

// Ce scrie utilizatorul: „6000”, „6.000”, „6 000,50” → bani; null = nu e o sumă validă
fun parseAmount(text: String): Money? {
    val cleaned = text.trim().replace(" ", "").replace("\u00A0", "")
    if (cleaned.isEmpty()) return null
    return runCatching { Money.parseRomanian(cleaned) }.getOrNull()?.takeIf { it.minorUnits > 0 }
}
