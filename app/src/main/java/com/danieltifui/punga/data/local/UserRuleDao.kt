package com.danieltifui.punga.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface UserRuleDao {
    // REPLACE: dacă schimbi părerea pentru același comerciant, regula se rescrie.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: UserRuleEntity)

    @Query("SELECT * FROM user_rules")
    suspend fun getAll(): List<UserRuleEntity>
}