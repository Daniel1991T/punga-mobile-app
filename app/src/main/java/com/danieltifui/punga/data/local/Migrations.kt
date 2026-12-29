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

    // v3 -> v4: nota utilizatorului pe tranzacție. Tranzacțiile existente rămân fără notă (NULL).
    val V3_TO_V4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE transactions ADD COLUMN note TEXT")
        }
    }

    // v4 -> v5: etichetele și legătura lor cu tranzacțiile
    val V4_TO_V5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `tags` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)"
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tags_name` ON `tags` (`name`)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `transaction_tags` (" +
                        "`transactionId` INTEGER NOT NULL, `tagId` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`transactionId`, `tagId`), " +
                        "FOREIGN KEY(`transactionId`) REFERENCES `transactions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                        "FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaction_tags_tagId` ON `transaction_tags` (`tagId`)")
        }
    }

    // v5 -> v6: textul brut al extraselor importate. Lunile importate înainte rămân fără text.
    val V5_TO_V6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `statements` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `month` TEXT NOT NULL, " +
                        "`importedAtMillis` INTEGER NOT NULL, `fileName` TEXT, `rawText` TEXT NOT NULL)"
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_statements_month` ON `statements` (`month`)")
        }
    }

    // v6 -> v7: împărțirea salariului pe categoriile tale (reguli, luni și împărțirea fiecărei luni)
    val V6_TO_V7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `salary_rules` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
                        "`kind` TEXT NOT NULL, `value` INTEGER NOT NULL, `position` INTEGER NOT NULL)"
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `salary_months` (" +
                        "`month` TEXT NOT NULL, `incomeMinor` INTEGER NOT NULL, PRIMARY KEY(`month`))"
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `salary_allocations` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `month` TEXT NOT NULL, " +
                        "`name` TEXT NOT NULL, `amountMinor` INTEGER NOT NULL, `ruleKind` TEXT, " +
                        "`ruleValue` INTEGER, `edited` INTEGER NOT NULL, `position` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`month`) REFERENCES `salary_months`(`month`) ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_salary_allocations_month` ON `salary_allocations` (`month`)")
        }
    }
}
