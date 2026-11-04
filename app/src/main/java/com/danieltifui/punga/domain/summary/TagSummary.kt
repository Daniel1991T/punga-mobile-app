package com.danieltifui.punga.domain.summary

import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.model.Transaction
import java.time.LocalDate

// O etichetă cu tot ce a strâns: „Vacanță Grecia · 2.340 lei · 14 tranzacții · 3–10 aug”
data class TagTotal(
    val name: String,
    val spent: Money,                  // plăți − retururi, fără transferuri (ca în Acasă)
    val transactions: List<Transaction>,   // cele mai noi primele
    val from: LocalDate,
    val to: LocalDate
)

object TagSummary {

    // Câte o intrare pentru fiecare etichetă folosită, cele cu activitate recentă primele
    fun totals(all: List<Transaction>): List<TagTotal> =
        all.flatMap { tx -> tx.tags.map { it to tx } }
            .groupBy({ it.first }, { it.second })
            .map { (name, list) ->
                TagTotal(
                    name = name,
                    spent = Money(list.sumOf { it.spendingMinor() }),
                    transactions = list.sortedByDescending { it.date },
                    from = list.minOf { it.date },
                    to = list.maxOf { it.date }
                )
            }
            .sortedByDescending { it.to }
}
