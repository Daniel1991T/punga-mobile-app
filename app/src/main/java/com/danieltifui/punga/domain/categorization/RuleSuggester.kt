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
            .mapNotNull { (_, corrected) -> suggestionFor(corrected, all, rules) }
            .filter { it.id !in dismissed }
            .sortedByDescending { it.corrections }
    }

    private fun suggestionFor(
        corrected: List<Transaction>,
        all: List<Transaction>,
        rules: List<CategoryRule>
    ): RuleSuggestion? {
        if (corrected.size < MIN_CORRECTIONS) return null
        // Corecturi în categorii diferite pentru același comerciant: nu ghicim
        val category = corrected.map { it.category }.distinct().singleOrNull() ?: return null
        // Regulile existente (ale tale sau implicite) dau deja această categorie
        if (corrected.all { categoryByRules(it.merchant, rules) == category }) return null

        val keyword = commonKeyword(corrected.map { it.merchant }) ?: return null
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

    // Partea comună de la începutul numelor, pe cuvinte întregi:
    // „spotify p1234 stockholm” + „spotify p5678 stockholm” → „spotify”.
    // Dacă nici primul cuvânt nu e comun („abc*111” + „abc*222”), luăm literele comune → „abc”.
    internal fun commonKeyword(merchants: List<String>): String? {
        val names = merchants.map { it.trim().lowercase() }
        val words = names.map { it.split(Regex("\\s+")) }
        val commonWords = words.first().indices
            .takeWhile { i -> words.all { it.size > i && it[i] == words.first()[i] } }
            .map { words.first()[it] }
        val raw = if (commonWords.isNotEmpty()) commonWords.joinToString(" ")
        else names.reduce { acc, name -> acc.commonPrefixWith(name) }
        val keyword = raw.trimEnd { !it.isLetterOrDigit() }
        return keyword.takeIf { it.length >= MIN_KEYWORD_LENGTH }
    }
}
