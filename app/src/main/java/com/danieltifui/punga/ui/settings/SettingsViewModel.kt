package com.danieltifui.punga.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.danieltifui.punga.data.backup.BackupManager
import com.danieltifui.punga.data.export.TransactionCsv
import com.danieltifui.punga.data.local.PungaDatabase
import com.danieltifui.punga.data.settings.SettingsStore
import com.danieltifui.punga.data.settings.ThemeMode
import com.danieltifui.punga.domain.importing.ReprocessStatements
import com.danieltifui.punga.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val settings: SettingsStore,
    private val repository: TransactionRepository,
    private val database: PungaDatabase,
    private val backup: BackupManager,
    private val reprocessStatements: ReprocessStatements
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = settings.themeMode
    val gpuEnabled: StateFlow<Boolean> = settings.gpuEnabled
    val lockEnabled: StateFlow<Boolean> = settings.lockEnabled

    // Oprirea nu cere amprenta (ești deja în aplicație); pornirea o cere, în MainActivity
    fun disableLock() = settings.setLockEnabled(false)

    // Câte luni au textul extrasului păstrat
    val statementCount: StateFlow<Int> = repository.observeStatementCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _reprocessing = MutableStateFlow(false)
    val reprocessing: StateFlow<Boolean> = _reprocessing.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun setTheme(mode: ThemeMode) = settings.setThemeMode(mode)
    fun setGpu(enabled: Boolean) = settings.setGpuEnabled(enabled)

    fun exportCsv(uri: Uri) {
        viewModelScope.launch {
            try {
                val items = repository.observeTransactions().first()
                withContext(Dispatchers.IO) {
                    val out = context.contentResolver.openOutputStream(uri) ?: error("Nu pot scrie fișierul")
                    out.use { it.write(TransactionCsv.build(items).toByteArray(Charsets.UTF_8)) }
                }
                _message.value = "Am exportat ${items.size} tranzacții."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Exportul a eșuat: ${e.message}"
            }
        }
    }

    // Recitește extrasele păstrate cu parserul actual; corecturile, notele și etichetele rămân
    fun reprocess() {
        if (_reprocessing.value) return
        viewModelScope.launch {
            _reprocessing.value = true
            try {
                val r = reprocessStatements()
                _message.value = "Am recitit ${r.months} luni (${r.transactions} tranzacții)." +
                        if (r.skipped > 0) " ${r.skipped} extrase n-au putut fi citite și au rămas neschimbate." else ""
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Reprocesarea a eșuat: ${e.message}"
            } finally {
                _reprocessing.value = false
            }
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            try {
                val s = backup.export(uri)
                _message.value = "Backup salvat: ${s.transactions} tranzacții și ${s.rules} reguli."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Backup-ul a eșuat: ${e.message}"
            }
        }
    }

    fun restoreBackup(uri: Uri) {
        viewModelScope.launch {
            try {
                val s = backup.restore(uri)
                _message.value = "Am restaurat ${s.transactions} tranzacții și ${s.rules} reguli."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Restaurarea a eșuat: ${e.message} Datele tale au rămas neschimbate."
            }
        }
    }
    // Șterge tranzacțiile și regulile tale. Modelul AI rămâne.
    fun deleteAllData() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { database.clearAllTables() }
            _message.value = "Datele au fost șterse."
        }
    }
}