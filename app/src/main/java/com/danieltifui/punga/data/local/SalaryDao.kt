package com.danieltifui.punga.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SalaryDao {

    // ---- reguli ----

    @Query("SELECT * FROM salary_rules ORDER BY position, id")
    fun observeRules(): Flow<List<SalaryRuleEntity>>

    @Query("SELECT * FROM salary_rules ORDER BY position, id")
    suspend fun getRules(): List<SalaryRuleEntity>

    @Insert
    suspend fun insertRule(rule: SalaryRuleEntity): Long

    @Update
    suspend fun updateRules(rules: List<SalaryRuleEntity>)

    @Query("DELETE FROM salary_rules WHERE id = :id")
    suspend fun deleteRule(id: Long)

    // ---- luni ----

    @Query("SELECT * FROM salary_months ORDER BY month")
    fun observeMonths(): Flow<List<SalaryMonthEntity>>

    @Query("SELECT * FROM salary_allocations ORDER BY month, position, id")
    fun observeAllocations(): Flow<List<SalaryAllocationEntity>>

    @Query("SELECT * FROM salary_months ORDER BY month")
    suspend fun getMonths(): List<SalaryMonthEntity>

    @Query("SELECT * FROM salary_allocations ORDER BY month, position, id")
    suspend fun getAllocations(): List<SalaryAllocationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMonth(month: SalaryMonthEntity)

    @Insert
    suspend fun insertAllocations(allocations: List<SalaryAllocationEntity>)

    @Query("DELETE FROM salary_allocations WHERE month = :month")
    suspend fun deleteAllocations(month: String)

    @Query("UPDATE salary_allocations SET amountMinor = :amountMinor, edited = 1 WHERE id = :id")
    suspend fun updateAllocationAmount(id: Long, amountMinor: Long)

    // Împărțirea lunii se șterge odată cu ea (CASCADE)
    @Query("DELETE FROM salary_months WHERE month = :month")
    suspend fun deleteMonth(month: String)

    // ---- backup ----

    @Insert
    suspend fun insertRules(rules: List<SalaryRuleEntity>)

    @Insert
    suspend fun insertMonths(months: List<SalaryMonthEntity>)

    @Query("DELETE FROM salary_rules")
    suspend fun deleteAllRules()

    @Query("DELETE FROM salary_months")
    suspend fun deleteAllMonths()
}
