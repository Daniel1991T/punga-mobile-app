package com.danieltifui.punga.ui.ai

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.danieltifui.punga.data.ai.ModelStore
import com.danieltifui.punga.domain.categorization.CategorizeWithAi
import com.danieltifui.punga.domain.categorization.DefaultCategoryRules
import com.danieltifui.punga.domain.categorization.MerchantClassifier
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AiUiState(
    val modelInstalled: Boolean = false,
    val isBusy: Boolean = false,
    val message: String? = null,
    val testLines: List<String> = emptyList(),
    val modelSizeBytes: Long = 0
)

@HiltViewModel
class AiViewModel @Inject constructor(
    private val modelStore: ModelStore,
    private val classifier: MerchantClassifier,
    private val categorizeWithAi: CategorizeWithAi
) : ViewModel() {

    private val _state = MutableStateFlow(AiUiState(modelInstalled = modelStore.isInstalled(), modelSizeBytes = modelStore.sizeBytes()))
    val state: StateFlow<AiUiState> = _state.asStateFlow()

    fun installModel(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, message = "Copiez modelul… poate dura câteva minute.") }
            try {
                modelStore.install(uri)
                _state.update { it.copy(isBusy = false, modelInstalled = true, modelSizeBytes = modelStore.sizeBytes(), message = "Model instalat.") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.update { it.copy(isBusy = false, message = "Instalarea a eșuat: ${e.message}") }
            }
        }
    }

    // Test: 4 comercianți din august, necategorizați de reguli
    fun runTest() {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, message = "Rulez modelul…", testLines = emptyList()) }
            try {
                val samples = listOf(
                    "LIDL 202_3",
                    "LUKOIL FARCASA ROM",
                    "CALIFAR PHARM Borca ROM",
                    "CARTURESTI ERA MALL C1 IASI ROM"
                )
                val start = System.nanoTime()
                val result = classifier.classify(samples, DefaultCategoryRules.categories)
                val seconds = (System.nanoTime() - start) / 1_000_000_000.0
                _state.update {
                    it.copy(
                        isBusy = false,
                        message = "Gata în ${"%.1f".format(seconds)} secunde.",
                        testLines = result.map { (merchant, category) ->
                            "$merchant → ${category ?: "(răspuns invalid)"}"
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {   // erorile native sunt Error, nu Exception
                _state.update { it.copy(isBusy = false, message = "Eroare: ${e.javaClass.simpleName}: ${e.message}") }
            }
        }
    }

    fun categorizeUncategorized() {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, message = "Rulez modelul… poate dura jumătate de minut.", testLines = emptyList()) }
            try {
                val start = System.nanoTime()
                val run = categorizeWithAi()
                val seconds = (System.nanoTime() - start) / 1_000_000_000.0
                _state.update {
                    it.copy(
                        isBusy = false,
                        message = if (run.total == 0) "Nu ai tranzacții necategorizate."
                        else "Categorizat ${run.categorized} din ${run.total} comercianți în ${"%.1f".format(seconds)} secunde.",
                        testLines = run.details.map { (merchant, category) ->
                            "$merchant → ${category ?: "(răspuns invalid)"}"
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.update { it.copy(isBusy = false, message = "Eroare: ${e.javaClass.simpleName}: ${e.message}") }
            }
        }
    }

    fun deleteModel() {
        modelStore.delete()
        _state.update {
            it.copy(modelInstalled = false, modelSizeBytes = 0L, message = "Modelul a fost șters.", testLines = emptyList())
        }
    }
}