package com.danieltifui.punga.domain.categorization

import com.danieltifui.punga.domain.model.CategorySource
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType
import javax.inject.Inject

class RuleBasedCategorizer @Inject constructor() {

    // Regulile utilizatorului se verifică primele, apoi cele implicite.
    fun categorize(
        tx: Transaction,
        userRules: List<CategoryRule> = emptyList()
    ): Transaction {
        if (tx.type == TransactionType.INCOME) {
            return tx.copy(category = INCOME_CATEGORY, categorySource = CategorySource.RULE)
        }
        val name = tx.merchant.lowercase()
        val rule = (userRules + DefaultCategoryRules.all)
            .firstOrNull { name.contains(it.keyword) } ?: return tx
        return tx.copy(category = rule.category, categorySource = CategorySource.RULE)
    }

    companion object {
        const val INCOME_CATEGORY = "Venit"
    }
}