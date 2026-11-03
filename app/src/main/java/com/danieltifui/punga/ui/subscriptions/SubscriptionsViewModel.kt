package com.danieltifui.punga.ui.subscriptions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.danieltifui.punga.data.settings.SettingsStore
import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.repository.TransactionRepository
import com.danieltifui.punga.domain.summary.Subscription
import com.danieltifui.punga.domain.summary.SubscriptionDetector
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class SubscriptionsUiState(
    val items: List<Subscription> = emptyList(),
    val hidden: List<Subscription> = emptyList()      // marcate de tine „Nu e abonament”
) {
    val monthlyTotal: Money get() = Money(items.sumOf { it.amount.minorUnits })
    val yearlyTotal: Money get() = Money(monthlyTotal.minorUnits * 12)
}

@HiltViewModel
class SubscriptionsViewModel @Inject constructor(
    repository: TransactionRepository,
    private val settings: SettingsStore
) : ViewModel() {

    val state: StateFlow<SubscriptionsUiState> =
        combine(repository.observeTransactions(), settings.hiddenSubscriptions) { all, hiddenKeys ->
            val (hidden, visible) = SubscriptionDetector.detect(all).partition { it.key in hiddenKeys }
            SubscriptionsUiState(items = visible, hidden = hidden)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SubscriptionsUiState())

    fun hide(subscription: Subscription) = settings.hideSubscription(subscription.key)

    fun show(subscription: Subscription) = settings.showSubscription(subscription.key)
}
