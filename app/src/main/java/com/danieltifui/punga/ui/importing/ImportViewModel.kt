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

    // Mai multe extrase: „Extras 3 din 9”; file = null cât rulează AI-ul la final
    data class BatchRunning(
        val index: Int,
        val total: Int,
        val file: ImportFile?,
        val aiRunning: Boolean = false,
        val aiMerchants: Int = 0
    ) : ImportFlow

    data class BatchDone(val items: List<BatchItem>, val aiCategorized: Int?, val aiError: String?) : ImportFlow
}

// Rezultatul unui fișier dintr-un import multiplu; error != null = n-a fost importat
data class BatchItem(
    val file: ImportFile,
    val month: YearMonth?,
    val newCount: Int,
    val totalCount: Int,
    val totalsMatch: Boolean,
    val error: String?
)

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
        if (!isBusy()) _flow.value = ImportFlow.Idle
    }

    // Un singur extras: ecranul cu cei trei pași și rezultatul detaliat
    fun importPdf(uri: Uri) {
        if (isBusy()) return
        viewModelScope.launch {
            val file = describe(uri)
            _flow.value = ImportFlow.Running(file, ImportProgress(step = 1))

            val single = try {
                importOne(uri, file) { _flow.value = ImportFlow.Running(file, it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ImportFailure) {
                _flow.value = ImportFlow.Failed(file, e.message.orEmpty(), e.notRecognized)
                return@launch
            } catch (e: Exception) {
                _flow.value = ImportFlow.Failed(file, "Importul a eșuat: ${e.message ?: "eroare necunoscută"}", false)
                return@launch
            }

            // AI pentru comercianții necunoscuți, doar dacă modelul e instalat și s-au adăugat
            // tranzacții noi. Dacă eșuează, importul rămâne valid.
            var result = single.result
            if (result.newCount > 0 && modelStore.isInstalled()) {
                _flow.value = ImportFlow.Running(
                    file, single.progress.copy(aiRunning = single.unknownMerchants > 0, aiMerchants = single.unknownMerchants)
                )
                val ai = runAi()
                result = result.copy(
                    aiCategorized = ai.categorized,
                    aiError = ai.error,
                    aiMerchants = if (ai.categorized != null) aiMerchantNames(result.month) else emptyList()
                )
            }
            _flow.value = ImportFlow.Done(file, result)
        }
    }

    // Mai multe extrase deodată: pe rând, apoi AI o singură dată pentru toate
    fun importPdfs(uris: List<Uri>) {
        val unique = uris.distinct()
        if (unique.isEmpty()) return
        if (unique.size == 1) return importPdf(unique.single())
        if (isBusy()) return
        viewModelScope.launch {
            val items = mutableListOf<BatchItem>()
            unique.forEachIndexed { index, uri ->
                val file = describe(uri)
                _flow.value = ImportFlow.BatchRunning(index + 1, unique.size, file)
                // Un fișier greșit nu oprește restul: îl notăm și mergem mai departe
                items += try {
                    val r = importOne(uri, file) {}.result
                    BatchItem(file, r.month, r.newCount, r.totalCount, r.totalsMatch, error = null)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: ImportFailure) {
                    BatchItem(file, null, 0, 0, false, e.message.orEmpty())
                } catch (e: Exception) {
                    BatchItem(file, null, 0, 0, false, "Importul a eșuat: ${e.message ?: "eroare necunoscută"}")
                }
            }

            var ai = AiOutcome(categorized = null, error = null)
            if (items.any { it.newCount > 0 } && modelStore.isInstalled()) {
                val unknown = repository.getUncategorizedMerchants().size
                _flow.value = ImportFlow.BatchRunning(unique.size, unique.size, null, aiRunning = unknown > 0, aiMerchants = unknown)
                ai = runAi()
            }
            // Lunile în ordine, fișierele nerecunoscute la final
            _flow.value = ImportFlow.BatchDone(
                items = items.sortedWith(compareBy<BatchItem, YearMonth?>(nullsLast()) { it.month }),
                aiCategorized = ai.categorized,
                aiError = ai.error
            )
        }
    }

    fun changeCategory(id: Long, category: String, applyToAll: Boolean) {
        viewModelScope.launch { repository.setCategory(id, category, applyToAll) }
    }

    // ---- ajutătoare ----

    private fun isBusy() = _flow.value is ImportFlow.Running || _flow.value is ImportFlow.BatchRunning

    // Fișierul nu e un extras acceptat (notRecognized) sau n-are text
    private class ImportFailure(message: String, val notRecognized: Boolean) : Exception(message)

    private data class SingleImport(val result: ImportResult, val progress: ImportProgress, val unknownMerchants: Int)

    private data class AiOutcome(val categorized: Int?, val error: String?)

    private suspend fun describe(uri: Uri): ImportFile {
        val pages = runCatching { pdfReader.pageCount(uri) }.getOrNull()
        return fileInfo(uri).copy(pages = pages)
    }

    // Citește, recunoaște, categorizează după reguli și salvează un extras. Fără AI.
    private suspend fun importOne(uri: Uri, file: ImportFile, onProgress: (ImportProgress) -> Unit): SingleImport {
        val text = pdfReader.read(uri)
        if (text.isBlank()) throw ImportFailure("Fișierul nu conține text care poate fi citit.", true)
        if (!parser.canParse(text)) throw ImportFailure("Fișierul nu pare un extras BRD.", true)
        onProgress(ImportProgress(step = 2))

        val statement = parser.parse(text)
        val list = statement.transactions
        val expensesCount = list.count { it.type == TransactionType.EXPENSE }
        val incomeCount = list.count { it.type == TransactionType.INCOME }
        val refundCount = list.count { it.type == TransactionType.REFUND }

        val userRules = repository.getUserRules()
        val categorized = inheritRefundCategories(list.map { categorizer.categorize(it, userRules) })
        val byRules = categorized.count { it.category != null }
        val unknownMerchants = categorized
            .filter { it.type != TransactionType.INCOME && it.category == null }
            .map { it.merchant }.distinct().size

        val progress = ImportProgress(
            step = 3,
            readDetail = listOfNotNull(
                file.pages?.let { "$it pagini" },
                periodText(list)?.let { "perioada $it" }
            ).joinToString(" · ").ifEmpty { null },
            findDetail = "${transactionsText(list.size)} · $expensesCount cheltuieli, $incomeCount încasări" +
                    if (refundCount > 0) ", $refundCount retururi" else "",
            categorizeDetail = "$byRules după reguli" +
                    if (unknownMerchants > 0) " · $unknownMerchants de verificat" else ""
        )
        onProgress(progress)

        val added = repository.importTransactions(categorized)
        // Păstrăm textul extrasului pentru o reprocesare viitoare (luna cu cele mai multe tranzacții)
        monthOf(list)?.let { repository.saveStatement(it, file.name, text) }
        return SingleImport(buildResult(statement, added), progress, unknownMerchants)
    }

    private suspend fun runAi(): AiOutcome = try {
        AiOutcome(categorized = categorizeWithAi().categorized, error = null)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        AiOutcome(categorized = null, error = "Categorizarea AI a eșuat: ${e.message}")
    }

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