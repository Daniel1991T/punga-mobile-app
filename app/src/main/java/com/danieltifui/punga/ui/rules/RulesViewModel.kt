package com.danieltifui.punga.ui.rules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.danieltifui.punga.domain.categorization.CategoryRule
import com.danieltifui.punga.domain.model.CategorySource   // verifică pachetul
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType
import com.danieltifui.punga.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RulesViewModel @Inject constructor(
    private val repository: TransactionRepository
) : ViewModel() {

    val userRules: StateFlow<List<CategoryRule>> = repository.observeUserRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val transactions: StateFlow<List<Transaction>> = repository.observeTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Salvează regula și o aplică imediat tranzacțiilor existente (cele neatinse de tine)
    fun addRule(keyword: String, category: String) {
        val key = keyword.trim().lowercase()
        if (key.length < 2) return
        viewModelScope.launch {
            repository.addUserRule(key, category)
            transactions.value
                .filter {
                    it.type == TransactionType.EXPENSE &&
                            it.categorySource != CategorySource.USER &&
                            it.merchant.lowercase().contains(key)
                }
                .forEach { repository.setCategory(it.id, category, applyToAll = false) }
        }
    }

    // Tranzacțiile deja categorisate de regulă rămân cum sunt; regula nu se mai aplică la importuri noi
    fun deleteRule(keyword: String) {
        viewModelScope.launch { repository.deleteUserRule(keyword) }
    }
}