package com.danieltifui.punga.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [TransactionEntity::class, UserRuleEntity::class, TagEntity::class, TransactionTagEntity::class],
    version = 5,
    exportSchema = true
)
abstract class PungaDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun userRuleDao(): UserRuleDao
    abstract fun tagDao(): TagDao
}