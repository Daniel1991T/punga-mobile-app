package com.danieltifui.punga.ui.subscriptions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.repository.TransactionRepository
import com.danieltifui.punga.domain.summary.Subscription
import com.danieltifui.punga.domain.summary.SubscriptionDetector
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class SubscriptionsUiState(
    val items: List<Subscription> = emptyList()
) {
    val monthlyTotal: Money get() = Money(items.sumOf { it.amount.minorUnits })
    val yearlyTotal: Money get() = Money(monthlyTotal.minorUnits * 12)
}

@HiltViewModel
class SubscriptionsViewModel @Inject constructor(
    repository: TransactionRepository
) : ViewModel() {

    val state: StateFlow<SubscriptionsUiState> = repository.observeTransactions()
        .map { SubscriptionsUiState(SubscriptionDetector.detect(it)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SubscriptionsUiState())
}