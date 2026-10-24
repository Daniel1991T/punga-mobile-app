package com.danieltifui.punga.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object Migrations {
    // v1 -> v2: coloanele pentru categorie. Tranzacțiile vechi rămân cu NULL.
    val V1_TO_V2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE transactions ADD COLUMN category TEXT")
            db.execSQL("ALTER TABLE transactions ADD COLUMN categorySource TEXT")
        }
    }

    // v2 -> v3: tabelul cu regulile învățate
    val V2_TO_V3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS user_rules (" +
                        "keyword TEXT NOT NULL, category TEXT NOT NULL, PRIMARY KEY(keyword))"
            )
        }
    }

    // v3 -> v4: cheia de deduplicare devine compusă
    val V3_TO_V4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("DROP INDEX IF EXISTS index_transactions_operationId")
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS index_transactions_dedupe " +
                        "ON transactions (operationId, epochDay, type, amountMinor, merchant)"
            )
        }
    }
}