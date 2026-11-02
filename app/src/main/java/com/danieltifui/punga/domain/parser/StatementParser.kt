package com.danieltifui.punga.domain.parser

import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType

// Contract comun pentru parserele de extrase: câte unul pentru fiecare bancă
interface StatementParser {
    // Spune dacă textul extras aparține băncii acestui parser
    fun canParse(text: String): Boolean

    // Transformă textul unui extras în tranzacții și cifre de control
    fun parse(text: String): ParsedStatement
}

data class ParsedStatement(
    val transactions: List<Transaction>,
    // Cifrele scrise în extras, folosite ca să verificăm că am citit totul corect
    val openingBalance: Money?,
    val closingBalance: Money?,
    val totalDebit: Money?,
    val totalCredit: Money?
) {
    // Suma tranzacțiilor de un anumit tip
    fun totalOf(type: TransactionType): Money =
        transactions.filter { it.type == type }
            .fold(Money(0)) { total, transaction -> total + transaction.amount }

    // Toți banii intrați în cont: încasări + retururi (coloana Credit)
    fun creditTotal(): Money = totalOf(TransactionType.INCOME) + totalOf(TransactionType.REFUND)

    // Adevărat dacă ce am citit se potrivește cu totalurile tipărite de bancă
    val matchesStatementTotals: Boolean
        get() = totalDebit == totalOf(TransactionType.EXPENSE) &&
                totalCredit == creditTotal()
}