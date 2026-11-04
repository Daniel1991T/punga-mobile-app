package com.danieltifui.punga.domain.model.domain.categorization

import com.danieltifui.punga.domain.categorization.CategoryRule
import com.danieltifui.punga.domain.categorization.RuleSuggester
import com.danieltifui.punga.domain.categorization.merchantKey
import com.danieltifui.punga.domain.model.CategorySource
import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RuleSuggesterTest {

    private val subscriptions = "Abonamente și servicii digitale"
    private var nextId = 1L

    private fun tx(
        merchant: String,
        category: String?,
        source: CategorySource?,
        type: TransactionType = TransactionType.EXPENSE
    ) = Transaction(
        date = LocalDate.of(2026, 10, 1),
        type = type,
        amount = Money(2999),
        merchant = merchant,
        operationId = null,
        category = category,
        categorySource = source,
        id = nextId++,
    )

    @Test
    fun twoCorrections_suggestCommonKeyword() {
        val all = listOf(
            tx("SPOTIFY P1234 Stockholm", subscriptions, CategorySource.USER),
            tx("SPOTIFY P5678 Stockholm", subscriptions, CategorySource.USER),
            tx("SPOTIFY P9012 Stockholm", "Altele", CategorySource.AI)
        )

        val suggestion = RuleSuggester.suggest(all, emptyList()).single()

        assertEquals("spotify", suggestion.keyword)
        assertEquals(subscriptions, suggestion.category)
        assertEquals(2, suggestion.corrections)
        assertEquals(1, suggestion.affected)          // a treia, pusă de AI, ar fi corectată
    }

    @Test
    fun oneCorrection_isNotEnough() {
        val all = listOf(tx("SPOTIFY P1234 Stockholm", subscriptions, CategorySource.USER))
        assertTrue(RuleSuggester.suggest(all, emptyList()).isEmpty())
    }

    @Test
    fun contradictoryCorrections_giveNoSuggestion() {
        val all = listOf(
            tx("SPOTIFY P1234 Stockholm", subscriptions, CategorySource.USER),
            tx("SPOTIFY P5678 Stockholm", "Altele", CategorySource.USER)
        )
        assertTrue(RuleSuggester.suggest(all, emptyList()).isEmpty())
    }

    @Test
    fun existingRule_coversCorrections() {
        val all = listOf(
            tx("SPOTIFY P1234 Stockholm", subscriptions, CategorySource.USER),
            tx("SPOTIFY P5678 Stockholm", subscriptions, CategorySource.USER)
        )
        val rules = listOf(CategoryRule("spotify", subscriptions))
        assertTrue(RuleSuggester.suggest(all, rules).isEmpty())
    }

    @Test
    fun dismissedSuggestion_isNotShownAgain() {
        val all = listOf(
            tx("SPOTIFY P1234 Stockholm", subscriptions, CategorySource.USER),
            tx("SPOTIFY P5678 Stockholm", subscriptions, CategorySource.USER)
        )
        val dismissed = setOf("spotify|$subscriptions")
        assertTrue(RuleSuggester.suggest(all, emptyList(), dismissed).isEmpty())
    }

    @Test
    fun incomeCorrections_areIgnored() {
        val all = listOf(
            tx("ANGAJATOR SRL salariu", "Venit", CategorySource.USER, TransactionType.INCOME),
            tx("ANGAJATOR SRL prima", "Venit", CategorySource.USER, TransactionType.INCOME)
        )
        assertTrue(RuleSuggester.suggest(all, emptyList()).isEmpty())
    }

    @Test
    fun merchantKey_dropsChangingCodes() {
        assertEquals("pdfe.com", merchantKey("PDFE.COM* X6BD8L Sant Cugat de ESP"))
        assertEquals("reelshort", merchantKey("REELSHORT-394294587 SUNNYVALE USA"))
        assertEquals("spotify", merchantKey("SPOTIFY P1234 Stockholm"))
        assertEquals("kaufland ro", merchantKey("KAUFLAND RO 123"))
        assertEquals("ntp*mavio bucuresti rom", merchantKey("NTP*mavio BUCURESTI ROM"))
    }

    @Test
    fun sameCodeEveryTime_stillGivesShortKeyword() {
        val all = listOf(
            tx("REELSHORT-394294587 SUNNYVALE USA", subscriptions, CategorySource.USER),
            tx("REELSHORT-394294587 SUNNYVALE USA", subscriptions, CategorySource.USER)
        )
        assertEquals("reelshort", RuleSuggester.suggest(all, emptyList()).single().keyword)
    }

    @Test
    fun differentMerchantsBehindSameProcessor_areNotMerged() {
        val all = listOf(
            tx("NTP*mavio BUCURESTI ROM", "Mobilă", CategorySource.USER),
            tx("NTP*emag BUCURESTI ROM", "Mobilă", CategorySource.USER)
        )
        assertTrue(RuleSuggester.suggest(all, emptyList()).isEmpty())
    }
}
