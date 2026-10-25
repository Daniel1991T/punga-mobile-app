package com.danieltifui.punga.domain.summary

import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType
import javax.inject.Inject

// Banii trimiși prin transfer nu sunt cheltuieli: îi numărăm separat
const val TRANSFERS_CATEGORY = "Transferuri"

fun Transaction.isTransferOut(): Boolean =
    type == TransactionType.EXPENSE && category == TRANSFERS_CATEGORY

// Cheltuială reală: ieșire de bani care nu e transfer
fun Transaction.isSpending(): Boolean =
    type == TransactionType.EXPENSE && category != TRANSFERS_CATEGORY

data class CategoryTotal(
    val category: String,
    val total: Money,
    val count: Int,
    val percent: Double          // din totalul cheltuielilor (fără transferuri)
)

data class SpendingSummary(
    val income: Money,
    val expenses: Money,
    val transfers: Money,                 // transferuri trimise, în afara cheltuielilor
    val byCategory: List<CategoryTotal>   // sortate descrescător după sumă
)

class SpendingSummarizer @Inject constructor() {

    fun summarize(transactions: List<Transaction>): SpendingSummary {
        val spending = transactions.filter { it.isSpending() }
        val incomeTotal = transactions
            .filter { it.type == TransactionType.INCOME }
            .fold(Money(0)) { acc, tx -> acc + tx.amount }
        val transferTotal = transactions
            .filter { it.isTransferOut() }
            .fold(Money(0)) { acc, tx -> acc + tx.amount }
        val expenseTotal = spending.fold(Money(0)) { acc, tx -> acc + tx.amount }

        val byCategory = spending
            .groupBy { it.category ?: UNCATEGORIZED }
            .map { (category, list) ->
                val total = list.fold(Money(0)) { acc, tx -> acc + tx.amount }
                val percent =
                    if (expenseTotal.minorUnits == 0L) 0.0
                    else total.minorUnits * 100.0 / expenseTotal.minorUnits
                CategoryTotal(category, total, list.size, percent)
            }
            .sortedByDescending { it.total.minorUnits }

        return SpendingSummary(incomeTotal, expenseTotal, transferTotal, byCategory)
    }

    companion object {
        const val UNCATEGORIZED = "Necategorizată"
    }
}