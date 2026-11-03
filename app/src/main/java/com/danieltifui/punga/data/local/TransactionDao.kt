package com.danieltifui.punga.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    // Flow: UI-ul se actualizează singur când se schimbă datele.
    @Query("SELECT * FROM transactions ORDER BY epochDay DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    // IGNORE: dacă operationId există deja, rândul e sărit.
    // Rezultatul are -1 pentru rândurile ignorate.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<TransactionEntity>): List<Long>

    @Query("UPDATE transactions SET category = :category, categorySource = :source WHERE id = :id")
    suspend fun updateCategory(id: Long, category: String, source: String)

    @Query("UPDATE transactions SET note = :note WHERE id = :id")
    suspend fun updateNote(id: Long, note: String?)

    @Query("SELECT merchant FROM transactions WHERE id = :id")
    suspend fun getMerchant(id: Long): String?

    @Query("SELECT * FROM transactions")
    suspend fun getAll(): List<TransactionEntity>

    @Query("SELECT DISTINCT merchant FROM transactions WHERE category IS NULL")
    suspend fun getUncategorizedMerchants(): List<String>

    // Doar rândurile fără categorie: nu atingem ce a setat utilizatorul sau o regulă.
    @Query("UPDATE transactions SET category = :category, categorySource = :source WHERE merchant = :merchant AND category IS NULL")
    suspend fun setCategoryForMerchant(merchant: String, category: String, source: String)

    @Query("DELETE FROM transactions WHERE epochDay BETWEEN :fromDay AND :toDay")
    suspend fun deleteBetween(fromDay: Long, toDay: Long)

    // Pentru restaurarea din backup
    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}