package com.danieltifui.punga.domain.parser

import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// Parser pentru extrasele BRD, în formatul produs de PdfBox cu sortByPosition = true
class BrdStatementParser : StatementParser {

    override fun canParse(text: String): Boolean =
        text.contains("BRD-Groupe Societe Generale")

    override fun parse(text: String): ParsedStatement {
        val lines = text.lines().map { it.trim() }
        val transactions = splitIntoBlocks(lines).map { parseBlock(it) }
        return ParsedStatement(
            transactions = transactions,
            openingBalance = findAmount(lines, OPENING_BALANCE, group = 1),
            closingBalance = findAmount(lines, CLOSING_BALANCE, group = 1),
            totalDebit = findAmount(lines, TOTALS, group = 1),
            totalCredit = findAmount(lines, TOTALS, group = 2)
        )
    }

    // O tranzacție brută: linia cu data + liniile de detalii de sub ea
    private class RawBlock(val header: MatchResult) {
        val details = mutableListOf<String>()
    }

    private fun splitIntoBlocks(lines: List<String>): List<RawBlock> {
        val blocks = mutableListOf<RawBlock>()
        var current: RawBlock? = null
        for (line in lines) {
            val header = HEADER.matchEntire(line)
            when {
                header != null -> {
                    val block = RawBlock(header)
                    blocks.add(block)
                    current = block
                }
                // De aici începe rezumatul extrasului, nu mai sunt tranzacții
                END_MARKERS.any { line.startsWith(it) } -> current = null
                // Antet sau subsol de pagină: îl ignorăm, dar păstrăm tranzacția curentă,
                // pentru că detaliile ei pot continua pe pagina următoare
                NOISE_PREFIXES.any { line.startsWith(it) } -> Unit
                else -> current?.details?.add(line)
            }
        }
        return blocks
    }

    private fun parseBlock(block: RawBlock): Transaction {
        val (dateText, description, amountText) = block.header.destructured
        val isIncome = isIncomeDescription(description)
        return Transaction(
            date = LocalDate.parse(dateText, DATE_FORMAT),
            type = if (isIncome) TransactionType.INCOME else TransactionType.EXPENSE,
            amount = Money.parseRomanian(amountText),
            merchant = cashWithdrawalMerchant(description, extractMerchant(block.details, fallback = description)),
            operationId = block.details.firstOrNull { OPERATION_ID.matches(it) }
        )
    }

    // La retragerile de la bancomat, comerciantul extras e doar adresa bancomatului.
// Punem în față „Retragere numerar”, ca regula implicită să le recunoască oriunde.
    private fun cashWithdrawalMerchant(description: String, merchant: String): String =
        when {
            !description.startsWith("Retrageri de numerar") -> merchant
            merchant == description -> "Retragere numerar"
            else -> "Retragere numerar · $merchant"
        }

    // La plățile cu cardul, comerciantul e pe liniile de după "Card nr...."
    private fun extractMerchant(details: List<String>, fallback: String): String {
        val cardIndex = details.indexOfFirst { it.startsWith("Card nr") }
        if (cardIndex == -1) return fallback
        val merchant = details.drop(cardIndex + 1).joinToString(" ")
            .substringBefore(" Orig:") // taie informația despre cursul valutar
            .trim()
        return merchant.ifEmpty { fallback }
    }

    private fun findAmount(lines: List<String>, regex: Regex, group: Int): Money? =
        lines.firstNotNullOfOrNull { regex.matchEntire(it)?.groupValues?.get(group) }
            ?.let { Money.parseRomanian(it) }

    private companion object {
        const val AMOUNT = """\d{1,3}(?:\.\d{3})*,\d{2}"""

        // "01/09/2026 Utilizare POS comerciant strain. 23,99 30/08/2026"
        val HEADER = Regex("""^(\d{2}/\d{2}/\d{4}) (.+?) ($AMOUNT) (\d{2}/\d{2}/\d{4})$""")
        val OPENING_BALANCE = Regex("""^Sold initial / Start balance ($AMOUNT)$""")
        val CLOSING_BALANCE = Regex("""^Sold final / End balance ($AMOUNT)$""")
        val TOTALS = Regex("""^Total debit / Total credit ($AMOUNT) ($AMOUNT)$""")
        // "OP 1828203/90916", "OPH481", "NC 2609280653280055"
        val OPERATION_ID = Regex("""^(OP \S+|OPH\d+|NC \d+)$""")
        val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

        val NOISE_PREFIXES = listOf(
            "BRD-Groupe", "Mihalache", "Tel:+4021", "255/06.08",
            "PJR01INCR", "Pag.", "Data oper.", "Trans.Date"
        )
        val END_MARKERS = listOf("Total debit / Total credit", "Sold final / End balance")

    }
}

// Venit: descrierea începe cu "Incasare", sau e un "Transfer credit" care conține "Incasare".
// "Transfer credit-Plata intrab." este o plată trimisă, deci cheltuială.
// Venit: „Incasare…” sau un transfer credit de tip încasare / retur. „Transfer credit-Plata…” e cheltuială.
internal fun isIncomeDescription(description: String): Boolean {
    val d = description.trim()
    return d.startsWith("Incasare") ||
            (d.startsWith("Transfer credit") && (d.contains("Incasare") || d.contains("Retur")))
}