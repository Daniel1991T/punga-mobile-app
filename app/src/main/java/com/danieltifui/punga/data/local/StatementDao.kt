package com.danieltifui.punga.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StatementDao {

    // REPLACE: un extras nou pentru aceeași lună îl înlocuiește pe cel vechi
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(statement: StatementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(statements: List<StatementEntity>)

    @Query("SELECT * FROM statements ORDER BY month")
    suspend fun getAll(): List<StatementEntity>

    // Pentru Setări: câte luni au textul salvat
    @Query("SELECT COUNT(*) FROM statements")
    fun observeCount(): Flow<Int>

    @Query("DELETE FROM statements WHERE month = :month")
    suspend fun deleteMonth(month: String)

    @Query("DELETE FROM statements")
    suspend fun deleteAll()
}
