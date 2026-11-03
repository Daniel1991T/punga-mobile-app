package com.danieltifui.punga.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [TransactionEntity::class, UserRuleEntity::class],
    version = 4,
    exportSchema = true
)
abstract class PungaDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun userRuleDao(): UserRuleDao
}