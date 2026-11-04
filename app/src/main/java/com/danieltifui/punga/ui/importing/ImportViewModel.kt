package com.danieltifui.punga.ui.importing

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.danieltifui.punga.data.ai.ModelStore
import com.danieltifui.punga.domain.categorization.CategorizeWithAi
import com.danieltifui.punga.domain.categorization.RuleBasedCategorizer
import com.danieltifui.punga.domain.categorization.merchantKey
import com.danieltifui.punga.domain.model.CategorySource   // verifică pachetul exact
import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType
import com.danieltifui.punga.domain.model.isCredit
import com.danieltifui.punga.domain.parser.ParsedStatement
import com.danieltifui.punga.domain.parser.StatementParser
import com.danieltifui.punga.domain.pdf.PdfTextReader
import com.danieltifui.punga.domain.repository.TransactionRepository
import com.danieltifui.punga.ui.format.transactionsText
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

// Rezultatul unui import, pentru ecranul „Import finalizat”
data class ImportResult(
    val newCount: Int,
    val totalCount: Int,
    val totalsMatch: Boolean,
    val aiCategorized: Int? = null,           // null = AI nu a rulat
    val month: YearMonth? = null,
    val expenses: Money? = null,
    val income: Money? = null,
    val net: Money? = null,
    val expensesMatch: Boolean? = null,       // null = extrasul nu are totalul respectiv
    val incomeMatch: Boolean? = null,
    val balanceMatch: Boolean? = null,
    val aiMerchants: List<String> = emptyList(),
    val aiError: String? = null
)

data class ImportFile(val name: String, val sizeBytes: Long?, val pages: Int?)

// Ce se vede în ecranul cu cei trei pași
data class ImportProgress(
    val step: Int = 1,                        // 1 citesc · 2 găsesc tranzacțiile · 3 categorizez
    val readDetail: String? = null,
    val findDetail: String? = null,
    val categorizeDetail: String? = null,
    val aiRunning: Boolean = false,
    val aiMerchants: Int = 0
)

sealed interface ImportFlow {
    data object Idle : ImportFlow
    data class Running(val file: ImportFile, val progress: ImportProgress) : ImportFlow
    data class Done(val file: ImportFile, val result: ImportResult) : ImportFlow
    data class Failed(val file: ImportFile?, val message: String, val notRecognized: Boolean) : ImportFlow
}

@HiltViewModel
class ImportViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val repository: TransactionRepository,
    private val pdfReader: PdfTextReader,
    private val parser: StatementParser,
    private val categorizer: RuleBasedCategorizer,
    private val modelStore: ModelStore,
    private val categorizeWithAi: CategorizeWithAi
) : ViewModel() {

    private val _flow = MutableStateFlow<ImportFlow>(ImportFlow.Idle)
    val flow: StateFlow<ImportFlow> = _flow

    // Înapoi la ecranul de alegere (nu întrerupe un import în curs)
    fun reset() {
        if (_flow.value !is ImportFlow.Running) _flow.value = ImportFlow.Idle
    }

    fun importPdf(uri: Uri) {
        if (_flow.value is ImportFlow.Running) return
        viewModelScope.launch {
            val pages = runCatching { pdfReader.pageCount(uri) }.getOrNull()
            val file = fileInfo(uri).copy(pages = pages)
            _flow.value = ImportFlow.Running(file, ImportProgress(step = 1))

            var result: ImportResult
            var progress: ImportProgress
            var unknownMerchants: Int
            try {
                val text = pdfReader.read(uri)
                if (text.isBlank()) {
                    _flow.value = ImportFlow.Failed(file, "Fișierul nu conține text care poate fi citit.", true)
                    return@launch
                }
                if (!parser.canParse(text)) {
                    _flow.value = ImportFlow.Failed(file, "Fișierul nu pare un extras BRD.", true)
                    return@launch
                }
                _flow.value = ImportFlow.Running(file, ImportProgress(step = 2))

                val statement = parser.parse(text)
                val list = statement.transactions
                val expensesCount = list.count { it.type == TransactionType.EXPENSE }
                val incomeCount = list.count { it.type == TransactionType.INCOME }
                val refundCount = list.count { it.type == TransactionType.REFUND }

                val userRules = repository.getUserRules()
                val categorized = inheritRefundCategories(list.map { categorizer.categorize(it, userRules) })
                val byRules = categorized.count { it.category != null }
                unknownMerchants = categorized
                    .filter { it.type != TransactionType.INCOME && it.category == null }
                    .map { it.merchant }.distinct().size

                progress = ImportProgress(
                    step = 3,
                    readDetail = listOfNotNull(
                        pages?.let { "$it pagini" },
                        periodText(list)?.let { "perioada $it" }
                    ).joinToString(" · ").ifEmpty { null },
                    findDetail = "${transactionsText(list.size)} · $expensesCount cheltuieli, $incomeCount încasări" +
                            if (refundCount > 0) ", $refundCount retururi" else "",
                    categorizeDetail = "$byRules după reguli" +
                            if (unknownMerchants > 0) " · $unknownMerchants de verificat" else ""
                )
                _flow.value = ImportFlow.Running(file, progress)

                val added = repository.importTransactions(categorized)
                // Păstrăm textul extrasului pentru o reprocesare viitoare (luna cu cele mai multe tranzacții)
                monthOf(list)?.let { repository.saveStatement(it, file.name, text) }
                result = buildResult(statement, added)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _flow.value = ImportFlow.Failed(file, "Importul a eșuat: ${e.message ?: "eroare necunoscută"}", false)
                return@launch
            }

            // AI pentru comercianții necunoscuți, doar dacă modelul e instalat și s-au adăugat
            // tranzacții noi. Dacă eșuează, importul rămâne valid.
            if (result.newCount > 0 && modelStore.isInstalled()) {
                _flow.value = ImportFlow.Running(
                    file, progress.copy(aiRunning = unknownMerchants > 0, aiMerchants = unknownMerchants)
                )
                try {
                    val run = categorizeWithAi()
                    result = result.copy(
                        aiCategorized = run.categorized,
                        aiMerchants = aiMerchantNames(result.month)
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    result = result.copy(aiError = "Categorizarea AI a eșuat: ${e.message}")
                }
            }
            _flow.value = ImportFlow.Done(file, result)
        }
    }

    fun changeCategory(id: Long, category: String, applyToAll: Boolean) {
        viewModelScope.launch { repository.setCategory(id, category, applyToAll) }
    }

    // ---- ajutătoare ----

    private fun buildResult(statement: ParsedStatement, added: Int): ImportResult {
        val list = statement.transactions
        val expenses = list.filter { it.type == TransactionType.EXPENSE }.fold(Money(0)) { a, t -> a + t.amount }
        // Încasări + retururi: tot ce a intrat în cont, ca să comparăm cu Total credit din extras
        val income = list.filter { it.type.isCredit }.fold(Money(0)) { a, t -> a + t.amount }
        val net = income - expenses
        val opening = statement.openingBalance
        val closing = statement.closingBalance
        return ImportResult(
            newCount = added,
            totalCount = list.size,
            totalsMatch = statement.matchesStatementTotals,
            month = monthOf(list),
            expenses = expenses,
            income = income,
            net = net,
            expensesMatch = statement.totalDebit?.let { it.minorUnits == expenses.minorUnits },
            incomeMatch = statement.totalCredit?.let { it.minorUnits == income.minorUnits },
            balanceMatch = if (opening != null && closing != null)
                (opening + net).minorUnits == closing.minorUnits else null
        )
    }

    // Un retur fără categorie o ia de la ultima plată la același comerciant,
    // din extrasul curent sau din cele importate înainte
    private suspend fun inheritRefundCategories(list: List<Transaction>): List<Transaction> {
        if (list.none { it.type == TransactionType.REFUND && it.category == null }) return list
        val known = (repository.observeTransactions().first() + list)
            .filter { it.type == TransactionType.EXPENSE && it.category != null }
            .sortedBy { it.date }
            .associate { merchantKey(it.merchant) to it.category!! }   // ultima plată câștigă
        return list.map { tx ->
            val inherited = known[merchantKey(tx.merchant)]
            if (tx.type == TransactionType.REFUND && tx.category == null && inherited != null)
                tx.copy(category = inherited, categorySource = CategorySource.RULE)
            else tx
        }
    }

    // Luna extrasului: cea în care cad cele mai multe tranzacții
    private fun monthOf(list: List<Transaction>): YearMonth? =
        list.groupingBy { YearMonth.from(it.date) }.eachCount().maxByOrNull { it.value }?.key

    // Primii comercianți categorisiți de model în luna importată
    private suspend fun aiMerchantNames(month: YearMonth?): List<String> {
        if (month == null) return emptyList()
        return repository.observeTransactions().first()
            .filter { it.categorySource == CategorySource.AI && YearMonth.from(it.date) == month }
            .map { it.merchant }
            .distinct()
            .take(3)
    }

    private fun fileInfo(uri: Uri): ImportFile {
        context.contentResolver.query(
            uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null
        )?.use { c ->
            if (c.moveToFirst()) {
                val name = c.getString(0) ?: "extras.pdf"
                val size = if (c.isNull(1)) null else c.getLong(1)
                return ImportFile(name, size, null)
            }
        }
        return ImportFile("extras.pdf", null, null)
    }

    private fun periodText(list: List<Transaction>): String? {
        val from: LocalDate = list.minOfOrNull { it.date } ?: return null
        val to: LocalDate = list.maxOf { it.date }
        val ro = Locale.forLanguageTag("ro-RO")
        return if (YearMonth.from(from) == YearMonth.from(to))
            "${from.dayOfMonth}–${to.format(DateTimeFormatter.ofPattern("d MMM yyyy", ro))}"
        else
            "${from.format(DateTimeFormatter.ofPattern("d MMM", ro))} – ${to.format(DateTimeFormatter.ofPattern("d MMM yyyy", ro))}"
    }
}