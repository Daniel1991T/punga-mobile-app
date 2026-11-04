package com.danieltifui.punga.ui.tags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.danieltifui.punga.domain.repository.TransactionRepository
import com.danieltifui.punga.domain.summary.TagSummary
import com.danieltifui.punga.domain.summary.TagTotal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TagsViewModel @Inject constructor(
    private val repository: TransactionRepository
) : ViewModel() {

    // Etichetele cu totalul lor, din toate lunile
    val tags: StateFlow<List<TagTotal>> = repository.observeTransactions()
        .map { TagSummary.totals(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Scoate eticheta de pe toate tranzacțiile; tranzacțiile rămân
    fun delete(name: String) {
        viewModelScope.launch { repository.deleteTag(name) }
    }
}
