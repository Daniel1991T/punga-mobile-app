package com.danieltifui.punga.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// Textul brut al unui extras importat, câte unul pe lună.
// Cu el putem reciti luna cu un parser mai bun, fără să mai căutăm PDF-ul.
@Entity(
    tableName = "statements",
    indices = [Index(value = ["month"], unique = true)]
)
data class StatementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val month: String,             // „2026-10” (YearMonth.toString())
    val importedAtMillis: Long,
    val fileName: String?,
    val rawText: String
)
