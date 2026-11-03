package com.danieltifui.punga.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// Rândul din tabelul SQLite. Banii sunt stocați ca Long (bani), data ca epochDay.
@Entity(
    tableName = "transactions",
    // Cheie de deduplicare: operationId singur NU e unic (comisioanele și avansurile se repetă).
    indices = [
        Index(
            name = "index_transactions_dedupe",
            value = ["operationId", "epochDay", "type", "amountMinor", "merchant"],
            unique = true
        )
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val type: String,          // „INCOME" sau "EXPENSE”
    val amountMinor: Long,
    val currency: String,
    val merchant: String,
    val operationId: String?,
    val category: String?,
    val categorySource: String?,
    val note: String? = null       // din v4
)