package com.danieltifui.punga.ui.summary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.repository.TransactionRepository
import com.danieltifui.punga.domain.summary.SpendingSummarizer
import com.danieltifui.punga.domain.summary.SpendingSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject

data class SummaryUiState(
    val months: List<YearMonth> = emptyList(),   // sortate de la cea mai nouă la cea mai veche
    val selected: YearMonth? = null,
    val summary: SpendingSummary? = null,
    val transactionCount: Int = 0,
    val monthTransactions: List<Transaction> = emptyList()
)

@HiltViewModel
class SummaryViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val summarizer: SpendingSummarizer
) : ViewModel() {

    // null = "cea mai recentă lună"
    private val requestedMonth = MutableStateFlow<YearMonth?>(null)

    val state: StateFlow<SummaryUiState> =
        combine(repository.observeTransactions(), requestedMonth) { all, requested ->
            val months = all.map { YearMonth.from(it.date) }.distinct().sortedDescending()
            val selected = requested?.takeIf { it in months } ?: months.firstOrNull()
            val inMonth = all.filter { YearMonth.from(it.date) == selected }
            SummaryUiState(months, selected, summarizer.summarize(inMonth), inMonth.size, inMonth)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SummaryUiState())

    fun selectMonth(month: YearMonth) {
        requestedMonth.value = month
    }

    fun deleteMonth(month: YearMonth) {
        viewModelScope.launch { repository.deleteMonth(month) }
    }
}