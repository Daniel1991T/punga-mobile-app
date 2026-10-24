package com.danieltifui.punga.domain.summary

import com.danieltifui.punga.domain.categorization.RuleBasedCategorizer
import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.parser.BrdStatementParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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
}