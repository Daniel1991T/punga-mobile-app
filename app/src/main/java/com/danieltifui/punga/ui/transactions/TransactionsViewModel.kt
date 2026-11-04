package com.danieltifui.punga.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.danieltifui.punga.data.settings.SettingsStore
import com.danieltifui.punga.domain.categorization.AddRule
import com.danieltifui.punga.domain.categorization.RuleSuggester
import com.danieltifui.punga.domain.categorization.RuleSuggestion
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType
import com.danieltifui.punga.domain.model.cleanTagNames
import com.danieltifui.punga.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val addRule: AddRule,
    private val settings: SettingsStore
) : ViewModel() {

    // Toate lunile: ca să numărăm câte tranzacții afectează o regulă
    val all: StateFlow<List<Transaction>> = repository.observeTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Etichetele existente, pentru sugestii în foaia tranzacției
    val tagNames: StateFlow<List<String>> = repository.observeTagNames()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Regula propusă după o corectură; null = nimic de propus
    private val _suggestion = MutableStateFlow<RuleSuggestion?>(null)
    val suggestion: StateFlow<RuleSuggestion?> = _suggestion.asStateFlow()

    // Salvează ce s-a schimbat în foaia tranzacției: nota, etichetele și, la plăți, categoria
    fun save(tx: Transaction, category: String, applyToAll: Boolean, note: String, tags: List<String>) {
        viewModelScope.launch {
            val cleaned = note.trim().ifEmpty { null }
            if (cleaned != tx.note) repository.setNote(tx.id, cleaned)
            if (cleanTagNames(tags) != tx.tags) repository.setTags(tx.id, tags)
            // Încasările nu au categorie de ales: rămân „Venit”
            if (tx.type != TransactionType.INCOME) changeCategory(tx.id, category, applyToAll)
        }
    }

    private suspend fun changeCategory(id: Long, category: String, applyToAll: Boolean) {
        repository.setCategory(id, category, applyToAll)
        // Cu „aplică la toate” regula există deja; altfel vedem dacă am învățat ceva
        if (!applyToAll) _suggestion.value = suggestionAfterCorrection(id, category)
    }

    // Sugestia pentru comerciantul tocmai corectat, dacă aceasta e cel puțin a doua corectură
    private suspend fun suggestionAfterCorrection(id: Long, category: String): RuleSuggestion? {
        val all = repository.observeTransactions().first()
        val merchant = all.firstOrNull { it.id == id }?.merchant?.lowercase() ?: return null
        return RuleSuggester.suggest(all, repository.getUserRules(), settings.dismissedSuggestions.value)
            .firstOrNull { it.category == category && merchant.contains(it.keyword) }
    }

    fun acceptSuggestion() {
        val suggestion = _suggestion.value ?: return
        _suggestion.value = null
        viewModelScope.launch { addRule(suggestion.keyword, suggestion.category) }
    }

    // forever = true: „Nu, mulțumesc” (nu mai propunem); false: dialog închis, rămâne în Reguli
    fun dismissSuggestion(forever: Boolean) {
        val suggestion = _suggestion.value ?: return
        _suggestion.value = null
        if (forever) settings.dismissSuggestion(suggestion.id)
    }
}
