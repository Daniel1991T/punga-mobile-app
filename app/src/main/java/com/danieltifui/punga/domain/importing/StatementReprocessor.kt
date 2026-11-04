package com.danieltifui.punga.domain.importing

import com.danieltifui.punga.domain.model.CategorySource
import com.danieltifui.punga.domain.model.Transaction

// Când recitim un extras, nu vrem să pierdem ce ai lucrat pe el: corecturile de categorie,
// notele și etichetele. Le mutăm de pe tranzacțiile vechi pe cele noi, potrivite după
// operațiune, dată și sumă (tipul poate să se schimbe: asta e de obicei motivul reprocesării).
object StatementReprocessor {

    private data class Key(val operationId: String?, val date: java.time.LocalDate, val amountMinor: Long)

    private fun Transaction.key() = Key(operationId, date, amount.minorUnits)

    fun merge(parsed: List<Transaction>, old: List<Transaction>): List<Transaction> {
        // Aceeași cheie poate apărea de mai multe ori (comisioane identice): le luăm pe rând
        val pool = old.groupBy { it.key() }.mapValues { (_, list) -> ArrayDeque(list) }
        return parsed.map { tx ->
            val previous = pool[tx.key()]?.removeFirstOrNull() ?: return@map tx
            // Corectura ta câștigă mereu; altfel, regula de acum câștigă; altfel, ce era (de ex. AI)
            val keepOldCategory = previous.categorySource == CategorySource.USER || tx.category == null
            tx.copy(
                category = if (keepOldCategory) previous.category else tx.category,
                categorySource = if (keepOldCategory) previous.categorySource else tx.categorySource,
                note = previous.note,
                tags = previous.tags
            )
        }
    }
}
