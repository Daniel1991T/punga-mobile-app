package com.danieltifui.punga.ui.rules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.danieltifui.punga.data.settings.SettingsStore
import com.danieltifui.punga.domain.categorization.AddRule
import com.danieltifui.punga.domain.categorization.CategoryRule
import com.danieltifui.punga.domain.categorization.RuleSuggester
import com.danieltifui.punga.domain.categorization.RuleSuggestion
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RulesViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val addRuleUseCase: AddRule,
    private val settings: SettingsStore
) : ViewModel() {

    val userRules: StateFlow<List<CategoryRule>> = repository.observeUserRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val transactions: StateFlow<List<Transaction>> = repository.observeTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Reguli propuse din corecturile tale, fără cele refuzate
    val suggestions: StateFlow<List<RuleSuggestion>> =
        combine(repository.observeTransactions(), repository.observeUserRules(), settings.dismissedSuggestions) { all, rules, dismissed ->
            RuleSuggester.suggest(all, rules, dismissed)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Salvează regula și o aplică imediat tranzacțiilor existente (cele neatinse de tine)
    fun addRule(keyword: String, category: String) {
        viewModelScope.launch { addRuleUseCase(keyword, category) }
    }

    fun acceptSuggestion(suggestion: RuleSuggestion) = addRule(suggestion.keyword, suggestion.category)

    fun dismissSuggestion(suggestion: RuleSuggestion) = settings.dismissSuggestion(suggestion.id)

    // Tranzacțiile deja categorisate de regulă rămân cum sunt; regula nu se mai aplică la importuri noi
    fun deleteRule(keyword: String) {
        viewModelScope.launch { repository.deleteUserRule(keyword) }
    }
}
