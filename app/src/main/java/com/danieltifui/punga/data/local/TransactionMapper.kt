package com.danieltifui.punga.data.local

import com.danieltifui.punga.domain.model.CategorySource
import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType
import java.time.LocalDate

fun Transaction.toEntity() = TransactionEntity(
    epochDay = date.toEpochDay(),
    type = type.name,
    amountMinor = amount.minorUnits,
    currency = amount.currency,
    merchant = merchant,
    operationId = operationId,
    category = category,
    categorySource = categorySource?.name,
    note = note
)

// Etichetele vin din alt tabel: le primim separat
fun TransactionEntity.toDomain(tags: List<String> = emptyList()) = Transaction(
    date = LocalDate.ofEpochDay(epochDay),
    type = TransactionType.valueOf(type),
    amount = Money(amountMinor, currency),
    merchant = merchant,
    operationId = operationId,
    category = category,
    categorySource = categorySource?.let { CategorySource.valueOf(it) },
    note = note,
    tags = tags,
    id = id
)