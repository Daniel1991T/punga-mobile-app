package com.danieltifui.punga.domain.model

import java.time.LocalDate

// INCOME = bani primiți (salariu, încasări); EXPENSE = plăți;
// REFUND = bani primiți înapoi pentru o plată (retur): scad din cheltuieli, nu sunt venit
enum class TransactionType { INCOME, EXPENSE, REFUND }

// Bani intrați în cont: încasări și retururi (coloana Credit din extras)
val TransactionType.isCredit: Boolean
    get() = this != TransactionType.EXPENSE

data class Transaction(
    val date: LocalDate,
    val type: TransactionType,
    val amount: Money,
    val merchant: String,
    val operationId: String?,
    val category: String? = null,              // null = încă necategorizată
    val categorySource: CategorySource? = null,
    val note: String? = null,                  // notă scrisă de utilizator; null = fără notă
    val id: Long = 0,
    val tags: List<String> = emptyList(),
)