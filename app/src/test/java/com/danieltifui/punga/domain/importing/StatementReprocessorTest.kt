package com.danieltifui.punga.domain.importing

import com.danieltifui.punga.domain.model.CategorySource
import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StatementReprocessorTest {

    private fun tx(
        op: String?, lei: Long, type: TransactionType = TransactionType.EXPENSE,
        category: String? = null, source: CategorySource? = null,
        note: String? = null, tags: List<String> = emptyList()
    ) = Transaction(
        date = LocalDate.of(2026, 10, 22), type = type, amount = Money(lei * 100),
        merchant = "PDFE.COM* X6BD8L", operationId = op,
        category = category, categorySource = source, note = note, tags = tags
    )

    @Test
    fun userWork_survivesReprocessing_evenWhenTypeChanges() {
        val old = listOf(
            tx("OP 1", 149, TransactionType.INCOME, "Abonamente", CategorySource.USER, "retur PDFE", listOf("Abonamente test"))
        )
        val parsed = listOf(tx("OP 1", 149, TransactionType.REFUND, "Venit", CategorySource.RULE))

        val merged = StatementReprocessor.merge(parsed, old).single()

        assertEquals(TransactionType.REFUND, merged.type)          // tipul nou, din parserul de acum
        assertEquals("Abonamente", merged.category)                // corectura ta rămâne
        assertEquals(CategorySource.USER, merged.categorySource)
        assertEquals("retur PDFE", merged.note)
        assertEquals(listOf("Abonamente test"), merged.tags)
    }

    @Test
    fun currentRule_replacesOldAiCategory() {
        val old = listOf(tx("OP 2", 50, category = "Altele", source = CategorySource.AI))
        val parsed = listOf(tx("OP 2", 50, category = "Supermarket", source = CategorySource.RULE))
        assertEquals("Supermarket", StatementReprocessor.merge(parsed, old).single().category)
    }

    @Test
    fun withoutRule_oldAiCategoryIsKept() {
        val old = listOf(tx("OP 3", 50, category = "Restaurant", source = CategorySource.AI))
        val parsed = listOf(tx("OP 3", 50))
        val merged = StatementReprocessor.merge(parsed, old).single()
        assertEquals("Restaurant", merged.category)
        assertEquals(CategorySource.AI, merged.categorySource)
    }

    @Test
    fun identicalCharges_areMatchedOneByOne() {
        val old = listOf(tx("NC 9", 5, note = "primul"), tx("NC 9", 5, note = "al doilea"))
        val parsed = listOf(tx("NC 9", 5), tx("NC 9", 5), tx("NC 9", 5))
        assertEquals(listOf("primul", "al doilea", null), StatementReprocessor.merge(parsed, old).map { it.note })
    }
}
