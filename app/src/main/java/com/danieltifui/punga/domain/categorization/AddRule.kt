package com.danieltifui.punga.domain.categorization

import com.danieltifui.punga.domain.model.CategorySource
import com.danieltifui.punga.domain.model.TransactionType
import com.danieltifui.punga.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

// Salvează o regulă a utilizatorului și o aplică imediat tranzacțiilor existente.
// Nu atinge tranzacțiile pe care utilizatorul le-a corectat deja manual.
class AddRule @Inject constructor(
    private val repository: TransactionRepository
) {
    suspend operator fun invoke(keyword: String, category: String) {
        val key = keyword.trim().lowercase()
        if (key.length < 2) return
        repository.addUserRule(key, category)
        repository.observeTransactions().first()
            .filter {
                it.type != TransactionType.INCOME &&           // plăți și retururi
                        it.categorySource != CategorySource.USER &&
                        it.merchant.lowercase().contains(key)
            }
            .forEach { repository.setCategory(it.id, category, applyToAll = false) }
    }
}
