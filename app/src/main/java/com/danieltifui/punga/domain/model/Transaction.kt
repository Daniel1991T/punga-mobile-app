package com.danieltifui.punga.domain.model

import java.time.LocalDate

enum class TransactionType { INCOME, EXPENSE }

data class Transaction(
    val date: LocalDate,
    val type: TransactionType,
    val amount: Money,
    val merchant: String,
    val operationId: String?,
    val category: String? = null,              // null = încă necategorizată
    val categorySource: CategorySource? = null,
    val id: Long = 0
)