package com.danieltifui.punga.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// Regulă învățată din corecțiile utilizatorului: cuvânt-cheie (litere mici) -> categorie
@Entity(tableName = "user_rules")
data class UserRuleEntity(
    @PrimaryKey val keyword: String,
    val category: String
)