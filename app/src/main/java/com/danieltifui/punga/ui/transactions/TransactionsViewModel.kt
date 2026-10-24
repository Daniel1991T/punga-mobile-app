package com.danieltifui.punga.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val repository: TransactionRepository
) : ViewModel() {

    // Toate lunile: ca să numărăm câte tranzacții afectează o regulă
    val all: StateFlow<List<Transaction>> = repository.observeTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun changeCategory(id: Long, category: String, applyToAll: Boolean) {
        viewModelScope.launch { repository.setCategory(id, category, applyToAll) }
    }
}