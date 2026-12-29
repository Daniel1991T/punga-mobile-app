package com.danieltifui.punga.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// O regulă de împărțire a salariului: „Economii 10%” sau „Chirie 1.500 lei”.
// kind = PERCENT (value în sutimi de procent: 1000 = 10%) sau FIXED (value în bani).
@Entity(tableName = "salary_rules")
data class SalaryRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kind: String,
    val value: Long,
    val position: Int
)

// Salariul unei luni („2026-12”), câte unul pe lună
@Entity(tableName = "salary_months")
data class SalaryMonthEntity(
    @PrimaryKey val month: String,
    val incomeMinor: Long
)

// Ce a primit o categorie într-o lună. Păstrăm și regula de atunci (ruleKind, ruleValue),
// ca lunile vechi să nu se schimbe când modifici regulile. edited = ai schimbat suma de mână.
@Entity(
    tableName = "salary_allocations",
    foreignKeys = [
        ForeignKey(
            entity = SalaryMonthEntity::class,
            parentColumns = ["month"],
            childColumns = ["month"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["month"])]
)
data class SalaryAllocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val month: String,
    val name: String,
    val amountMinor: Long,
    val ruleKind: String?,
    val ruleValue: Long?,
    val edited: Boolean,
    val position: Int
)
