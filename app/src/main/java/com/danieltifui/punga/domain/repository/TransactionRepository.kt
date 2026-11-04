package com.danieltifui.punga.domain.repository

import com.danieltifui.punga.domain.categorization.CategoryRule
import com.danieltifui.punga.domain.model.StoredStatement
import com.danieltifui.punga.domain.model.Transaction
import kotlinx.coroutines.flow.Flow
import java.time.YearMonth

interface TransactionRepository {
    fun observeTransactions(): Flow<List<Transaction>>

    // Returnează câte tranzacții NOI s-au adăugat (restul erau deja în bază).
    suspend fun importTransactions(items: List<Transaction>): Int

    // Corecție făcută de utilizator: sursa devine USER.
    // applyToAll: salvează o regulă și corectează toate tranzacțiile cu același comerciant.
    suspend fun setCategory(id: Long, category: String, applyToAll: Boolean)

    // Nota utilizatorului; null o șterge
    suspend fun setNote(id: Long, note: String?)

    // Înlocuiește etichetele tranzacției; numele noi creează etichete noi
    suspend fun setTags(id: Long, tags: List<String>)

    // Toate etichetele, alfabetic: pentru sugestii
    fun observeTagNames(): Flow<List<String>>

    // Șterge eticheta de pe toate tranzacțiile; tranzacțiile rămân
    suspend fun deleteTag(name: String)

    suspend fun getUserRules(): List<CategoryRule>

    suspend fun getUncategorizedMerchants(): List<String>

    // Salvează categoria aleasă de AI, doar pentru tranzacțiile încă necategorizate.
    suspend fun applyAiCategory(merchant: String, category: String)

    fun observeUserRules(): Flow<List<CategoryRule>>

    suspend fun addUserRule(keyword: String, category: String)

    suspend fun deleteUserRule(keyword: String)
    suspend fun deleteMonth(month: YearMonth)

    // Textul brut al extrasului, păstrat pentru reprocesare (unul pe lună)
    suspend fun saveStatement(month: YearMonth, fileName: String?, rawText: String)

    suspend fun getStatements(): List<StoredStatement>

    fun observeStatementCount(): Flow<Int>

    // Înlocuiește toate tranzacțiile lunii cu cele date, cu note și etichete, într-un singur pas
    suspend fun replaceMonth(month: YearMonth, items: List<Transaction>)
}