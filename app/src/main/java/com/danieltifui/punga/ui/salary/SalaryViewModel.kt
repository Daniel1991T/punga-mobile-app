package com.danieltifui.punga.ui.salary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.danieltifui.punga.data.salary.SalaryRepository
import com.danieltifui.punga.domain.salary.SalaryMonth
import com.danieltifui.punga.domain.salary.SplitKind
import com.danieltifui.punga.domain.salary.SplitRule
import com.danieltifui.punga.domain.salary.parseAmount
import com.danieltifui.punga.domain.salary.parsePercent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject

@HiltViewModel
class SalaryViewModel @Inject constructor(
    private val repository: SalaryRepository
) : ViewModel() {

    val rules: StateFlow<List<SplitRule>> = repository.rules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val months: StateFlow<List<SalaryMonth>> = repository.months
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Luna afișată în „Lună”; pornim de la luna curentă
    private val _selected = MutableStateFlow(YearMonth.now())
    val selected: StateFlow<YearMonth> = _selected.asStateFlow()

    fun previousMonth() { _selected.value = _selected.value.minusMonths(1) }
    fun nextMonth() { _selected.value = _selected.value.plusMonths(1) }

    // ---- luni ----

    // Salvează salariul și îl împarte după reguli. Întoarce mesajul de eroare sau null.
    fun saveSalary(month: YearMonth, text: String): String? {
        val income = parseAmount(text) ?: return "Scrie salariul, de exemplu 6.000 sau 6000,50."
        viewModelScope.launch { repository.saveMonth(month, income) }
        return null
    }

    // Împarte din nou salariul lunii după regulile de acum (sumele schimbate de mână se pierd)
    fun recalculate(month: SalaryMonth) {
        viewModelScope.launch { repository.saveMonth(month.month, month.income) }
    }

    fun editAllocation(id: Long, text: String): String? {
        val amount = parseAmount(text) ?: return "Scrie o sumă mai mare decât 0."
        viewModelScope.launch { repository.updateAllocation(id, amount) }
        return null
    }

    fun deleteMonth(month: YearMonth) {
        viewModelScope.launch { repository.deleteMonth(month) }
    }

    // ---- reguli ----

    // id = null: regulă nouă. Întoarce mesajul de eroare sau null.
    fun saveRule(id: Long?, name: String, kind: SplitKind, valueText: String): String? {
        val cleanName = name.trim().replace(Regex("\\s+"), " ")
        if (cleanName.isEmpty()) return "Dă un nume categoriei."
        if (rules.value.any { it.id != id && it.name.equals(cleanName, ignoreCase = true) }) {
            return "Ai deja o categorie „$cleanName”."
        }
        val value = when (kind) {
            SplitKind.PERCENT -> parsePercent(valueText) ?: return "Scrie un procent între 0 și 100, de exemplu 10 sau 12,5."
            SplitKind.FIXED -> parseAmount(valueText)?.minorUnits ?: return "Scrie o sumă mai mare decât 0."
        }
        viewModelScope.launch {
            if (id == null) repository.addRule(cleanName, kind, value)
            else repository.updateRule(SplitRule(cleanName, kind, value, id))
        }
        return null
    }

    fun deleteRule(id: Long) {
        viewModelScope.launch { repository.deleteRule(id) }
    }

    fun moveRule(id: Long, direction: Int) {
        viewModelScope.launch { repository.moveRule(id, direction) }
    }
}
