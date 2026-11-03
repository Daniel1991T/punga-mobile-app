package com.danieltifui.punga.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserRuleDao {
    // REPLACE: dacă schimbi părerea pentru același comerciant, regula se rescrie.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: UserRuleEntity)

    @Query("SELECT * FROM user_rules")
    suspend fun getAll(): List<UserRuleEntity>

    // Pentru ecranul de reguli: lista se actualizează singură
    @Query("SELECT * FROM user_rules ORDER BY keyword")
    fun observeAll(): Flow<List<UserRuleEntity>>

    @Query("DELETE FROM user_rules WHERE keyword = :keyword")
    suspend fun delete(keyword: String)

    // Pentru restaurarea din backup
    @Query("DELETE FROM user_rules")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rules: List<UserRuleEntity>)
}