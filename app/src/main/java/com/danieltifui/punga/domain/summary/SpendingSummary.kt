package com.danieltifui.punga.domain.summary

import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType
import javax.inject.Inject

data class CategoryTotal(
    val category: String,
    val total: Money,
    val count: Int,
    val percent: Double          // din totalul cheltuielilor
)

data class SpendingSummary(
    val income: Money,
    val expenses: Money,
    val byCategory: List<CategoryTotal>   // sortate descrescător după sumă
)

class SpendingSummarizer @Inject constructor() {

    fun summarize(transactions: List<Transaction>): SpendingSummary {
        val expenses = transactions.filter { it.type == TransactionType.EXPENSE }
        val incomeTotal = transactions
            .filter { it.type == TransactionType.INCOME }
            .fold(Money(0)) { acc, tx -> acc + tx.amount }
        val expenseTotal = expenses.fold(Money(0)) { acc, tx -> acc + tx.amount }

        val byCategory = expenses
            .groupBy { it.category ?: UNCATEGORIZED }
            .map { (category, list) ->
                val total = list.fold(Money(0)) { acc, tx -> acc + tx.amount }
                val percent =
                    if (expenseTotal.minorUnits == 0L) 0.0
                    else total.minorUnits * 100.0 / expenseTotal.minorUnits
                CategoryTotal(category, total, list.size, percent)
            }
            .sortedByDescending { it.total.minorUnits }

        return SpendingSummary(incomeTotal, expenseTotal, byCategory)
    }

    companion object {
        const val UNCATEGORIZED = "Necategorizată"
    }
}