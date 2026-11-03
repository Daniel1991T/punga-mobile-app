package com.danieltifui.punga.data.export

import com.danieltifui.punga.domain.model.Transaction

// CSV cu virgulă și punct zecimal (merge direct în pandas); BOM la început, ca Excel să citească diacriticele
object TransactionCsv {
    fun build(items: List<Transaction>): String {
        val sb = StringBuilder("\uFEFF")
        sb.append("data,tip,suma,moneda,comerciant,categorie,sursa_categorie,operatiune,nota\n")
        items.sortedBy { it.date }.forEach { tx ->
            val m = kotlin.math.abs(tx.amount.minorUnits)
            val fields = listOf(
                tx.date.toString(),
                tx.type.name,
                "${m / 100}.${(m % 100).toString().padStart(2, '0')}",
                tx.amount.currency,
                tx.merchant,
                tx.category.orEmpty(),
                tx.categorySource?.name.orEmpty(),
                tx.operationId.orEmpty(),
                tx.note.orEmpty()
            )
            sb.append(fields.joinToString(",") { escape(it) }).append('\n')
        }
        return sb.toString()
    }

    private fun escape(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\n' }) "\"" + value.replace("\"", "\"\"") + "\"" else value
}