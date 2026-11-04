package com.danieltifui.punga.domain.model.domain.categorization

import com.danieltifui.punga.domain.categorization.CategoryRule
import com.danieltifui.punga.domain.categorization.RuleBasedCategorizer
import com.danieltifui.punga.domain.model.CategorySource
import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class RuleBasedCategorizerTest {

    private val categorizer = RuleBasedCategorizer()

    private fun expense(merchant: String) = Transaction(
        date = LocalDate.of(2026, 9, 1),
        type = TransactionType.EXPENSE,
        amount = Money(1000),
        merchant = merchant,
        operationId = null,
    )

    @Test
    fun knownMerchant_getsCategoryFromRule() {
        val result = categorizer.categorize(expense("OMV 1734 Poi Teiului ROM"))
        assertEquals("Combustibil", result.category)
        assertEquals(CategorySource.RULE, result.categorySource)
    }

    @Test
    fun matching_isCaseInsensitive() {
        assertEquals("Combustibil", categorizer.categorize(expense("omv")).category)
        assertEquals("Combustibil", categorizer.categorize(expense("OMV")).category)
    }

    @Test
    fun unknownMerchant_staysUncategorized() {
        val result = categorizer.categorize(expense("MAGAZIN NECUNOSCUT SRL"))
        assertNull(result.category)
        assertNull(result.categorySource)
    }

    @Test
    fun income_isAlwaysIncomeCategory() {
        val income = expense("Incasare salariu").copy(type = TransactionType.INCOME)
        assertEquals("Venit", categorizer.categorize(income).category)
    }

    @Test
    fun userRule_winsOverDefaultRule() {
        val userRules = listOf(CategoryRule("omv 1734", "Altele"))
        val result = categorizer.categorize(expense("OMV 1734 Poi Teiului ROM"), userRules)
        assertEquals("Altele", result.category)
    }

    @Test
    fun userRule_doesNotAffectOtherMerchants() {
        val userRules = listOf(CategoryRule("omv 1734", "Altele"))
        val result = categorizer.categorize(expense("OMV 9999 Alt Loc"), userRules)
        assertEquals("Combustibil", result.category)
    }
}