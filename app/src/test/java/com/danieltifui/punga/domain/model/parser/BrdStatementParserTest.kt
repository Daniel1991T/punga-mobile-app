package com.danieltifui.punga.domain.model.parser

import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.model.TransactionType
import com.danieltifui.punga.domain.parser.BrdStatementParser
import com.danieltifui.punga.domain.parser.isIncomeDescription
import com.danieltifui.punga.domain.parser.isRefundDescription
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BrdStatementParserTest {

    private val parser = BrdStatementParser()

    // Extras real (anonimizat), în formatul produs de PdfBox cu sortByPosition = true
    private val statementText: String =
        javaClass.classLoader!!.getResource("brd_statement_2026_09.txt")!!.readText()

    private val statement = parser.parse(statementText)

    private fun totalOf(type: TransactionType): Money =
        statement.transactions.filter { it.type == type }
            .fold(Money(0)) { total, transaction -> total + transaction.amount }

    @Test
    fun canParse_recognizesBrdStatementOnly() {
        assertTrue(parser.canParse(statementText))
        assertFalse(parser.canParse("un text oarecare"))
    }

    @Test
    fun parse_findsAllTransactions() {
        assertEquals(62, statement.transactions.size)
    }

    @Test
    fun parse_totalsMatchTheStatement() {
        assertEquals(Money(690600), totalOf(TransactionType.INCOME))
        assertEquals(Money(548773), totalOf(TransactionType.EXPENSE))
        // Aceleași cifre ca cele tipărite de bancă la finalul extrasului
        assertEquals(statement.totalCredit, totalOf(TransactionType.INCOME))
        assertEquals(statement.totalDebit, totalOf(TransactionType.EXPENSE))
    }

    @Test
    fun parse_balancesAddUp() {
        // Sold inițial + venituri - cheltuieli = sold final
        val computed = statement.openingBalance!! +
                totalOf(TransactionType.INCOME) - totalOf(TransactionType.EXPENSE)
        assertEquals(statement.closingBalance, computed)
    }

    @Test
    fun parse_readsFirstTransaction() {
        val first = statement.transactions.first()
        assertEquals(LocalDate.of(2026, 9, 1), first.date)
        assertEquals(TransactionType.EXPENSE, first.type)
        assertEquals(Money(2399), first.amount)
        assertEquals("Google Play Apps Dublin IRL", first.merchant)
        assertEquals("OP 1828203/90916", first.operationId)
    }

    @Test
    fun parse_readsSalaryAsIncome() {
        val salary = statement.transactions.first { it.amount == Money(440600) }
        assertEquals(TransactionType.INCOME, salary.type)
        assertEquals(LocalDate.of(2026, 9, 8), salary.date)
    }

    @Test
    fun parse_keepsMerchantWhenDetailsContinueOnNextPage() {
        // Tranzacția e pe pagina 4, dar comerciantul apare abia pe pagina 5
        val transaction = statement.transactions.first { it.operationId == "OP 5932184/90921" }
        assertEquals("DUO VIO STEL SRL MAGAZIA ROM", transaction.merchant)
    }

    @Test
    fun parse_cutsForeignCurrencyInfoFromMerchant() {
        val transaction = statement.transactions.first { it.operationId == "OP 2076207/90918" }
        assertEquals("SPYPOINT 888-7797646 CAN", transaction.merchant)
        assertEquals(Money(7929), transaction.amount)
    }

    @Test
    fun parse_operationIdsAreUnique() {
        val ids = statement.transactions.map { it.operationId }
        assertTrue(ids.all { it != null })
        assertEquals(ids.size, ids.toSet().size)
        assertNotNull(ids.first())
    }

    @Test
    fun parse_reportsThatTotalsMatch() {
        assertTrue(statement.matchesStatementTotals)
    }

    @Test
    fun incomeDescription_distinguishesIncomingFromOutgoingTransfers() {
        assertTrue(isIncomeDescription("Transfer credit- Incasare intrab"))
        assertTrue(isIncomeDescription("Transfer credit-Incasare pe card"))
        assertTrue(isIncomeDescription("Incasare instant"))
        assertFalse(isIncomeDescription("Transfer credit-Plata intrab.ABB"))
        assertFalse(isIncomeDescription("Plata instant"))
        assertFalse(isIncomeDescription("Utilizare POS comerciant strain."))
        assertTrue(isIncomeDescription("Transfer credit - Retur fonduri"))
    }

    @Test
    fun `column marker decides credit, and returns become refunds`() {
        val text = """
            BRD-Groupe Societe Generale
            Sold initial / Start balance 100,00
            22/10/2026 Transfer credit - Retur fonduri 149,00~C 09/10/2026
            Card/Terminale
            OP 9959384/90931
            Card nr....0191
            PDFE.COM* X6BD8L Sant Cugat de ESP
            23/10/2026 Utilizare POS comerciant strain. 10,00~D 21/10/2026
            Card/Terminale
            OP 1/1
            Card nr....0191
            Magazin
            Total debit / Total credit 10,00 149,00
            Sold final / End balance 239,00
        """.trimIndent()

        val statement = BrdStatementParser().parse(text)

        assertEquals(TransactionType.REFUND, statement.transactions[0].type)
        assertEquals(TransactionType.EXPENSE, statement.transactions[1].type)
        // Returul face parte din Total credit, deci totalurile se potrivesc în continuare
        assertTrue(statement.matchesStatementTotals)
    }

    @Test
    fun refundDescription_recognizesReturns() {
        assertTrue(isRefundDescription("Transfer credit - Retur fonduri"))
        assertFalse(isRefundDescription("Transfer credit- Incasare intrab"))
        assertFalse(isRefundDescription("Incasare instant"))
    }
}