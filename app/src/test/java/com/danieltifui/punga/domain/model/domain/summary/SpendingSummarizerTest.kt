package com.danieltifui.punga.domain.summary

import com.danieltifui.punga.domain.categorization.RuleBasedCategorizer
import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType
import com.danieltifui.punga.domain.parser.BrdStatementParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SpendingSummarizerTest {

    private val summary = run {
        val text = javaClass.classLoader!!
            .getResource("brd_statement_2026_09.txt")!!
            .readText()
        val categorizer = RuleBasedCategorizer()
        val transactions = BrdStatementParser().parse(text).transactions
            .map { categorizer.categorize(it) }
        SpendingSummarizer().summarize(transactions)
    }

    @Test
    fun totals_matchStatement() {
        assertEquals(Money(548773), summary.expenses)   // 5.487,73
        assertEquals(Money(690600), summary.income)     // 6.906,00
    }

    @Test
    fun categoryTotals_addUpToExpenses() {
        val sum = summary.byCategory.sumOf { it.total.minorUnits }
        assertEquals(summary.expenses.minorUnits, sum)
    }

    @Test
    fun noUncategorizedExpenses() {
        assertTrue(summary.byCategory.none { it.category == SpendingSummarizer.UNCATEGORIZED })
    }

    @Test
    fun categories_areSortedDescending() {
        val totals = summary.byCategory.map { it.total.minorUnits }
        assertEquals(totals.sortedDescending(), totals)
    }

    private fun tx(type: TransactionType, lei: Long, category: String?) = Transaction(
        date = LocalDate.of(2026, 10, 15),
        type = type,
        amount = Money(lei * 100),
        merchant = "PDFE.COM",
        operationId = null,
        category = category,
    )

    @Test
    fun refund_reducesExpensesAndIsNotIncome() {
        val result = SpendingSummarizer().summarize(
            listOf(
                tx(TransactionType.EXPENSE, 149, "Abonamente"),
                tx(TransactionType.EXPENSE, 100, "Supermarket"),
                tx(TransactionType.REFUND, 149, "Abonamente"),
                tx(TransactionType.INCOME, 1000, "Venit")
            )
        )
        assertEquals(Money(10000), result.expenses)       // 249 − 149
        assertEquals(Money(100000), result.income)        // returul nu e venit
        // Categoria anulată complet dispare din listă
        assertEquals(listOf("Supermarket"), result.byCategory.map { it.category })
    }

    @Test
    fun refundLargerThanPayments_givesNegativeCategoryWithoutPercent() {
        val result = SpendingSummarizer().summarize(
            listOf(
                tx(TransactionType.EXPENSE, 149, "Abonamente"),
                tx(TransactionType.REFUND, 298, "Abonamente"),
                tx(TransactionType.EXPENSE, 200, "Supermarket")
            )
        )
        assertEquals(Money(5100), result.expenses)        // 149 + 200 − 298
        val subscriptions = result.byCategory.first { it.category == "Abonamente" }
        assertEquals(Money(-14900), subscriptions.total)
        assertEquals(0.0, subscriptions.percent, 0.0)
        assertEquals(100.0, result.byCategory.first { it.category == "Supermarket" }.percent, 0.001)
    }

    @Test
    fun refundedTransfer_reducesTransfers() {
        val result = SpendingSummarizer().summarize(
            listOf(
                tx(TransactionType.EXPENSE, 500, TRANSFERS_CATEGORY),
                tx(TransactionType.REFUND, 200, TRANSFERS_CATEGORY)
            )
        )
        assertEquals(Money(30000), result.transfers)
        assertEquals(Money(0), result.expenses)
    }
}
