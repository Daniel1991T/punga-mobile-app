package com.danieltifui.punga.domain.importing

import com.danieltifui.punga.domain.categorization.RuleBasedCategorizer
import com.danieltifui.punga.domain.parser.StatementParser
import com.danieltifui.punga.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.first
import java.time.YearMonth
import javax.inject.Inject

data class ReprocessResult(
    val months: Int,               // luni recitite
    val transactions: Int,         // tranzacții în lunile recitite, după reprocesare
    val skipped: Int               // texte pe care parserul de acum nu le mai recunoaște
)

// Recitește toate extrasele păstrate cu parserul actual și înlocuiește lunile lor,
// păstrând corecturile, notele și etichetele tale.
class ReprocessStatements @Inject constructor(
    private val repository: TransactionRepository,
    private val parser: StatementParser,
    private val categorizer: RuleBasedCategorizer
) {
    suspend operator fun invoke(): ReprocessResult {
        val statements = repository.getStatements()
        val all = repository.observeTransactions().first()
        val rules = repository.getUserRules()
        var months = 0
        var transactions = 0
        var skipped = 0

        for (statement in statements) {
            if (!parser.canParse(statement.rawText)) {
                skipped++
                continue
            }
            val parsed = parser.parse(statement.rawText).transactions
                .map { categorizer.categorize(it, rules) }
            if (parsed.isEmpty()) {
                skipped++          // nu ștergem o lună întreagă pe baza unui text din care nu iese nimic
                continue
            }
            val old = all.filter { YearMonth.from(it.date) == statement.month }
            repository.replaceMonth(statement.month, StatementReprocessor.merge(parsed, old))
            months++
            transactions += parsed.size
        }
        return ReprocessResult(months, transactions, skipped)
    }
}
