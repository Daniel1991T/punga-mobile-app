package com.danieltifui.punga.data.salary

import androidx.room.withTransaction
import com.danieltifui.punga.data.local.PungaDatabase
import com.danieltifui.punga.data.local.SalaryAllocationEntity
import com.danieltifui.punga.data.local.SalaryDao
import com.danieltifui.punga.data.local.SalaryMonthEntity
import com.danieltifui.punga.data.local.SalaryRuleEntity
import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.salary.Allocation
import com.danieltifui.punga.domain.salary.SalaryMonth
import com.danieltifui.punga.domain.salary.SalarySplitter
import com.danieltifui.punga.domain.salary.SplitKind
import com.danieltifui.punga.domain.salary.SplitRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

// Împărțirea salariului: separată de extrase și de tranzacții
@Singleton
class SalaryRepository @Inject constructor(
    private val dao: SalaryDao,
    private val database: PungaDatabase
) {
    val rules: Flow<List<SplitRule>> = dao.observeRules().map { list -> list.map { it.toDomain() } }

    // Lunile salvate, cu împărțirea lor, cele mai vechi primele
    val months: Flow<List<SalaryMonth>> =
        combine(dao.observeMonths(), dao.observeAllocations()) { months, allocations ->
            val byMonth = allocations.groupBy { it.month }
            months.mapNotNull { m ->
                val month = runCatching { YearMonth.parse(m.month) }.getOrNull() ?: return@mapNotNull null
                SalaryMonth(month, Money(m.incomeMinor), byMonth[m.month].orEmpty().map { it.toDomain() })
            }
        }

    // ---- reguli ----

    suspend fun addRule(name: String, kind: SplitKind, value: Long) {
        val next = (dao.getRules().maxOfOrNull { it.position } ?: -1) + 1
        dao.insertRule(SalaryRuleEntity(name = name, kind = kind.name, value = value, position = next))
    }

    suspend fun updateRule(rule: SplitRule) {
        val current = dao.getRules().firstOrNull { it.id == rule.id } ?: return
        dao.updateRules(listOf(current.copy(name = rule.name, kind = rule.kind.name, value = rule.value)))
    }

    suspend fun deleteRule(id: Long) = dao.deleteRule(id)

    // Mută regula cu un loc în sus (-1) sau în jos (+1)
    suspend fun moveRule(id: Long, direction: Int) {
        val list = dao.getRules().toMutableList()
        val from = list.indexOfFirst { it.id == id }
        val to = from + direction
        if (from == -1 || to !in list.indices) return
        list.add(to, list.removeAt(from))
        dao.updateRules(list.mapIndexed { index, rule -> rule.copy(position = index) })
    }

    // ---- luni ----

    // Salvează salariul lunii și îl împarte după regulile de acum
    suspend fun saveMonth(month: YearMonth, income: Money) {
        val rules = dao.getRules().map { it.toDomain() }
        val allocations = SalarySplitter.split(income, rules)
        // Salariul și împărțirea lui se înlocuiesc dintr-o dată
        database.withTransaction {
            dao.deleteAllocations(month.toString())
            dao.upsertMonth(SalaryMonthEntity(month.toString(), income.minorUnits))
            dao.insertAllocations(
                allocations.mapIndexed { index, a ->
                    SalaryAllocationEntity(
                        month = month.toString(),
                        name = a.name,
                        amountMinor = a.amount.minorUnits,
                        ruleKind = a.rule?.kind?.name,
                        ruleValue = a.rule?.value,
                        edited = false,
                        position = index
                    )
                }
            )
        }
    }

    suspend fun updateAllocation(id: Long, amount: Money) = dao.updateAllocationAmount(id, amount.minorUnits)

    suspend fun deleteMonth(month: YearMonth) = dao.deleteMonth(month.toString())
}

private fun SalaryRuleEntity.toDomain() = SplitRule(
    name = name,
    kind = runCatching { SplitKind.valueOf(kind) }.getOrDefault(SplitKind.FIXED),
    value = value,
    id = id
)

private fun SalaryAllocationEntity.toDomain(): Allocation {
    val kind = ruleKind?.let { runCatching { SplitKind.valueOf(it) }.getOrNull() }
    return Allocation(
        name = name,
        amount = Money(amountMinor),
        rule = if (kind != null && ruleValue != null) SplitRule(name, kind, ruleValue) else null,
        edited = edited,
        id = id
    )
}
