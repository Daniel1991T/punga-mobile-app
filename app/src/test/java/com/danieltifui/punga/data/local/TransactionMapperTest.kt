package com.danieltifui.punga.data.local

import com.danieltifui.punga.domain.model.CategorySource
import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class TransactionMapperTest {

    @Test
    fun noteSurvivesRoundTrip() {
        val tx = Transaction(
            date = LocalDate.of(2026, 10, 19),
            type = TransactionType.EXPENSE,
            amount = Money(44999),
            merchant = "NTP*mavio BUCURESTI ROM",
            operationId = "OP 1/1",
            category = "Mobilă",
            categorySource = CategorySource.USER,
            note = "Scaun birou, garanție 2 ani",
        )
        assertEquals(tx, tx.toEntity().toDomain())
    }

    @Test
    fun missingNote_staysNull() {
        val tx = Transaction(
            LocalDate.of(2026, 10, 19),
            TransactionType.INCOME,
            Money(100),
            "Salariu",
            null,
        )
        assertEquals(null, tx.toEntity().toDomain().note)
    }
}
