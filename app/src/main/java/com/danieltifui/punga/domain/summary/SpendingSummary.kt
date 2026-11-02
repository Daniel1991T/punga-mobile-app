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

// Contribuția la cheltuieli, cu semn: plățile adună, retururile scad din categoria lor
fun Transaction.spendingMinor(): Long = when {
    category == TRANSFERS_CATEGORY -> 0L
    type == TransactionType.EXPENSE -> amount.minorUnits
    type == TransactionType.REFUND -> -amount.minorUnits
    else -> 0L
}

// Contribuția la transferuri, cu semn: un transfer întors scade din transferuri
fun Transaction.transferMinor(): Long = when {
    category != TRANSFERS_CATEGORY -> 0L
    type == TransactionType.EXPENSE -> amount.minorUnits
    type == TransactionType.REFUND -> -amount.minorUnits
    else -> 0L
}

data class CategoryTotal(
    val category: String,
    val total: Money,
    val count: Int,
    val percent: Double          // din totalul categoriilor pozitive; 0 dacă retururile depășesc plățile
)

data class SpendingSummary(
    val income: Money,
    val expenses: Money,
    val transfers: Money,                 // transferuri trimise, în afara cheltuielilor
    val byCategory: List<CategoryTotal>   // sortate descrescător după sumă
)

class SpendingSummarizer @Inject constructor() {

    fun summarize(transactions: List<Transaction>): SpendingSummary {
        // Venituri: doar încasările; retururile nu sunt venit, ci scad din cheltuieli
        val incomeTotal = transactions
            .filter { it.type == TransactionType.INCOME }
            .fold(Money(0)) { acc, tx -> acc + tx.amount }
        val transferTotal = Money(transactions.sumOf { it.transferMinor() })
        val expenseTotal = Money(transactions.sumOf { it.spendingMinor() })

        // Plățile și retururile fiecărei categorii, cu semn
        val totals = transactions
            .filter { it.spendingMinor() != 0L }
            .groupBy { it.category ?: UNCATEGORIZED }
            .map { (category, list) -> Triple(category, list.sumOf { it.spendingMinor() }, list.size) }
            .filter { it.second != 0L }
        // Procentele se calculează din categoriile pozitive, ca donutul să însumeze 100%
        val positiveTotal = totals.filter { it.second > 0 }.sumOf { it.second }

        val byCategory = totals
            .map { (category, total, count) ->
                val percent =
                    if (total <= 0L || positiveTotal == 0L) 0.0
                    else total * 100.0 / positiveTotal
                CategoryTotal(category, Money(total), count, percent)
            }
            .sortedByDescending { it.total.minorUnits }

        return SpendingSummary(incomeTotal, expenseTotal, transferTotal, byCategory)
    }

    companion object {
        const val UNCATEGORIZED = "Necategorizată"
    }
}