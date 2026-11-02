package com.danieltifui.punga.domain.categorization

import com.danieltifui.punga.domain.model.CategorySource
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType

// O regulă propusă din corecturile tale: dacă numele comerciantului conține keyword → category
data class RuleSuggestion(
    val keyword: String,
    val category: String,
    val corrections: Int,      // câte tranzacții ai mutat tu în această categorie
    val affected: Int          // câte tranzacții existente, neatinse de tine, ar primi categoria acum
) {
    // Cheie stabilă, folosită ca să ținem minte sugestiile refuzate
    val id: String get() = "$keyword|$category"
}

// Învățare din corecturi: când muți de cel puțin două ori același comerciant
// în aceeași categorie, propunem o regulă care să o facă singură data viitoare.
object RuleSuggester {

    const val MIN_CORRECTIONS = 2
    private const val MIN_KEYWORD_LENGTH = 3

    fun suggest(
        all: List<Transaction>,
        userRules: List<CategoryRule>,
        dismissed: Set<String> = emptySet()
    ): List<RuleSuggestion> {
        val rules = userRules + DefaultCategoryRules.all
        return all
            .filter { it.categorySource == CategorySource.USER && it.type != TransactionType.INCOME && it.category != null }
            .groupBy { merchantKey(it.merchant) }
            .mapNotNull { (key, corrected) -> suggestionFor(key, corrected, all, rules) }
            .filter { it.id !in dismissed }
            .sortedByDescending { it.corrections }
    }

    private fun suggestionFor(
        keyword: String,               // numele comerciantului fără coduri (merchantKey)
        corrected: List<Transaction>,
        all: List<Transaction>,
        rules: List<CategoryRule>
    ): RuleSuggestion? {
        if (corrected.size < MIN_CORRECTIONS) return null
        // Corecturi în categorii diferite pentru același comerciant: nu ghicim
        val category = corrected.map { it.category }.distinct().singleOrNull() ?: return null
        // Regulile existente (ale tale sau implicite) dau deja această categorie
        if (corrected.all { categoryByRules(it.merchant, rules) == category }) return null

        if (keyword.length < MIN_KEYWORD_LENGTH) return null
        val affected = all.count {
            it.type != TransactionType.INCOME &&
                    it.categorySource != CategorySource.USER &&
                    it.category != category &&
                    it.merchant.lowercase().contains(keyword)
        }
        return RuleSuggestion(keyword, category, corrected.size, affected)
    }

    private fun categoryByRules(merchant: String, rules: List<CategoryRule>): String? {
        val name = merchant.lowercase()
        return rules.firstOrNull { name.contains(it.keyword) }?.category
    }
}
