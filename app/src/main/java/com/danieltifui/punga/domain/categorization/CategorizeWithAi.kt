package com.danieltifui.punga.domain.categorization

import com.danieltifui.punga.domain.repository.TransactionRepository
import javax.inject.Inject

data class AiRunResult(
    val total: Int,                                   // comercianți necategorizați găsiți
    val categorized: Int,                             // câți au primit categorie validă
    val details: List<Pair<String, String?>>         // comerciant -> categorie (sau null)
)

// Categorizează cu AI toți comercianții fără categorie. Nu atinge tranzacțiile deja categorizate.
class CategorizeWithAi @Inject constructor(
    private val repository: TransactionRepository,
    private val classifier: MerchantClassifier
) {
    suspend operator fun invoke(): AiRunResult {
        val merchants = repository.getUncategorizedMerchants()
        if (merchants.isEmpty()) return AiRunResult(0, 0, emptyList())

        val result = classifier.classify(merchants, DefaultCategoryRules.aiCategories)
        result.forEach { (merchant, category) ->
            if (category != null) repository.applyAiCategory(merchant, category)
        }
        return AiRunResult(
            total = merchants.size,
            categorized = result.count { it.value != null },
            details = result.map { it.key to it.value }
        )
    }
}