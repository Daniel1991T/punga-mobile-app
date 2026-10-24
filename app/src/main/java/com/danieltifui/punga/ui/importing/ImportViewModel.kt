package com.danieltifui.punga.ui.importing

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.danieltifui.punga.data.ai.ModelStore
import com.danieltifui.punga.domain.categorization.CategorizeWithAi
import com.danieltifui.punga.domain.categorization.RuleBasedCategorizer
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.parser.StatementParser
import com.danieltifui.punga.domain.pdf.PdfTextReader
import com.danieltifui.punga.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// Rezultatul ultimului import, pentru mesajul din UI
data class ImportResult(
    val newCount: Int,
    val totalCount: Int,
    val totalsMatch: Boolean,
    val aiCategorized: Int? = null      // null = AI nu a rulat
)

data class ImportUiState(
    val transactions: List<Transaction> = emptyList(),
    val isLoading: Boolean = false,
    val aiRunning: Boolean = false,
    val lastImport: ImportResult? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class ImportViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val pdfReader: PdfTextReader,
    private val parser: StatementParser,
    private val categorizer: RuleBasedCategorizer,
    private val modelStore: ModelStore,
    private val categorizeWithAi: CategorizeWithAi
) : ViewModel() {

    // Starea "temporară" a importului; lista vine din bază
    private data class ImportStatus(
        val isLoading: Boolean = false,
        val aiRunning: Boolean = false,
        val lastImport: ImportResult? = null,
        val errorMessage: String? = null
    )

    private val status = MutableStateFlow(ImportStatus())

    val uiState: StateFlow<ImportUiState> =
        combine(repository.observeTransactions(), status) { list, st ->
            ImportUiState(list, st.isLoading, st.aiRunning, st.lastImport, st.errorMessage)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ImportUiState())

    fun importPdf(uri: Uri) {
        viewModelScope.launch {
            status.update { ImportStatus(isLoading = true) }
            val result: ImportResult
            try {
                val text = pdfReader.read(uri)
                if (!parser.canParse(text)) {
                    status.update { ImportStatus(errorMessage = "Nu recunosc formatul extrasului. Momentan sunt suportate extrasele BRD.") }
                    return@launch
                }
                val statement = parser.parse(text)
                val userRules = repository.getUserRules()
                val categorized = statement.transactions.map { categorizer.categorize(it, userRules) }
                val added = repository.importTransactions(categorized)
                result = ImportResult(added, statement.transactions.size, statement.matchesStatementTotals)
                status.update { ImportStatus(lastImport = result) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                status.update { ImportStatus(errorMessage = "Importul a eșuat: ${e.message ?: "eroare necunoscută"}") }
                return@launch
            }

            // Pasul 2: AI pentru comercianții necunoscuți, doar dacă modelul e instalat
            // și s-au adăugat tranzacții noi. Dacă eșuează, importul rămâne valid.
            if (result.newCount > 0 && modelStore.isInstalled()) {
                status.update { it.copy(aiRunning = true) }
                try {
                    val run = categorizeWithAi()
                    status.update {
                        it.copy(aiRunning = false, lastImport = result.copy(aiCategorized = run.categorized))
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    status.update {
                        it.copy(
                            aiRunning = false,
                            errorMessage = "Importul a reușit, dar categorizarea AI a eșuat: ${e.message}"
                        )
                    }
                }
            }
        }
    }

    fun changeCategory(id: Long, category: String, applyToAll: Boolean) {
        viewModelScope.launch { repository.setCategory(id, category, applyToAll) }
    }
}