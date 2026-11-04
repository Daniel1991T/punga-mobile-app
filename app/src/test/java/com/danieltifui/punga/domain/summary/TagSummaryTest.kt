package com.danieltifui.punga.domain.summary

import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType
import com.danieltifui.punga.domain.model.cleanTagNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TagSummaryTest {

    private fun tx(day: Int, lei: Long, category: String, tags: List<String>, type: TransactionType = TransactionType.EXPENSE) =
        Transaction(
            date = LocalDate.of(2026, 8, day),
            type = type,
            amount = Money(lei * 100),
            merchant = "Comerciant $day",
            operationId = null,
            category = category,
            tags = tags
        )

    @Test
    fun totalsAcrossCategories_withRefundsAndWithoutTransfers() {
        val all = listOf(
            tx(3, 300, "Combustibil", listOf("Vacanță Grecia")),
            tx(5, 900, "Restaurant", listOf("Vacanță Grecia")),
            tx(6, 100, "Restaurant", listOf("Vacanță Grecia"), TransactionType.REFUND),
            tx(7, 500, TRANSFERS_CATEGORY, listOf("Vacanță Grecia")),     // nu e cheltuială
            tx(8, 50, "Supermarket", emptyList())
        )

        val grecia = TagSummary.totals(all).single()

        assertEquals("Vacanță Grecia", grecia.name)
        assertEquals(Money(110000), grecia.spent)          // 300 + 900 − 100
        assertEquals(4, grecia.transactions.size)
        assertEquals(LocalDate.of(2026, 8, 3), grecia.from)
        assertEquals(LocalDate.of(2026, 8, 7), grecia.to)
    }

    @Test
    fun transactionWithTwoTags_countsInBoth() {
        val all = listOf(tx(3, 200, "Mobilă", listOf("Casă", "Renovare")))
        val totals = TagSummary.totals(all)
        assertEquals(setOf("Casă", "Renovare"), totals.map { it.name }.toSet())
        assertTrue(totals.all { it.spent == Money(20000) })
    }

    @Test
    fun mostRecentTagsFirst() {
        val all = listOf(
            tx(3, 10, "Altele", listOf("Vechi")),
            tx(20, 10, "Altele", listOf("Nou"))
        )
        assertEquals(listOf("Nou", "Vechi"), TagSummary.totals(all).map { it.name })
    }

    @Test
    fun cleanTagNames_trimsAndRemovesDuplicates() {
        assertEquals(
            listOf("Vacanță Grecia", "Casă"),
            cleanTagNames(listOf("  Vacanță   Grecia ", "vacanță grecia", "", "Casă"))
        )
    }
}
