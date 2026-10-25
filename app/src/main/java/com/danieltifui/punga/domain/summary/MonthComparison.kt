package com.danieltifui.punga.domain.summary

import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType
import java.time.YearMonth

data class MonthTotal(val month: YearMonth, val expensesMinor: Long, val hasData: Boolean)

data class CategoryChange(val category: String, val currentMinor: Long, val previousMinor: Long)

object MonthComparison {

    // [count] luni care se termină cu [selected]; lunile fără nicio tranzacție au hasData = false
    fun monthlyTotals(all: List<Transaction>, selected: YearMonth, count: Int): List<MonthTotal> {
        val byMonth = all.groupBy { YearMonth.from(it.date) }
        return (count - 1 downTo 0).map { back ->
            val month = selected.minusMonths(back.toLong())
            val list = byMonth[month]
            MonthTotal(
                month = month,
                expensesMinor = list.orEmpty().filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount.minorUnits },
                hasData = list != null
            )
        }
    }

    // Categoriile cu cheltuieli în luna aleasă, față de luna calendaristică precedentă
    fun categoryChanges(all: List<Transaction>, selected: YearMonth): List<CategoryChange> {
        fun totals(month: YearMonth): Map<String, Long> =
            all.filter { YearMonth.from(it.date) == month && it.type == TransactionType.EXPENSE }
                .groupBy { it.category ?: "Altele" }
                .mapValues { (_, list) -> list.sumOf { it.amount.minorUnits } }

        val current = totals(selected)
        val previous = totals(selected.minusMonths(1))
        return current.map { (category, value) -> CategoryChange(category, value, previous[category] ?: 0L) }
            .sortedByDescending { it.currentMinor }
    }

    // Variația în procente; null dacă nu există bază de comparație
    fun percentChange(current: Long, previous: Long): Double? =
        if (previous <= 0L) null else (current - previous) * 100.0 / previous
}