package com.danieltifui.punga.domain.model.data.backup

import com.danieltifui.punga.data.backup.BackupData
import com.danieltifui.punga.data.backup.BackupJson
import com.danieltifui.punga.data.local.SalaryAllocationEntity
import com.danieltifui.punga.data.local.SalaryMonthEntity
import com.danieltifui.punga.data.local.SalaryRuleEntity
import com.danieltifui.punga.data.local.StatementEntity
import com.danieltifui.punga.data.local.TransactionEntity
import com.danieltifui.punga.data.local.UserRuleEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate

class BackupJsonTest {

    private val data = BackupData(
        transactions = listOf(
            TransactionEntity(
                id = 7,
                epochDay = LocalDate.of(2026, 10, 22).toEpochDay(),
                type = "REFUND",
                amountMinor = 14900,
                currency = "RON",
                merchant = "PDFE.COM* X6BD8L Sant Cugat",
                operationId = "OP 9959384/90931",
                category = "Abonamente și servicii digitale",
                categorySource = "RULE"
            ),
            TransactionEntity(
                id = 8, epochDay = LocalDate.of(2026, 10, 23).toEpochDay(), type = "EXPENSE",
                amountMinor = 1000, currency = "RON", merchant = "Magazin \"Ion\"",
                operationId = null, category = null, categorySource = null
            )
        ),
        userRules = listOf(UserRuleEntity("reelshort", "Abonamente și servicii digitale")),
        dismissedSuggestions = setOf("ntp|Mobilă"),
        hiddenSubscriptions = setOf("omv petrom"),
        transactionTags = mapOf(1 to listOf("Casă", "Renovare")),    // a doua tranzacție are două etichete
        statements = listOf(StatementEntity(month = "2026-10", importedAtMillis = 1_793_000_000_000, fileName = "extras.pdf", rawText = "BRD-Groupe\n22/10/2026 …")),
        salaryRules = listOf(SalaryRuleEntity(name = "Economii", kind = "PERCENT", value = 1000, position = 0)),
        salaryMonths = listOf(SalaryMonthEntity(month = "2026-12", incomeMinor = 600_000)),
        salaryAllocations = listOf(
            SalaryAllocationEntity(month = "2026-12", name = "Economii", amountMinor = 70_000, ruleKind = "PERCENT", ruleValue = 1000, edited = true, position = 0)
        )
    )

    @Test
    fun writeThenRead_keepsEverythingExceptIds() {
        val restored = BackupJson.read(BackupJson.write(data))

        // Id-urile se generează din nou la restaurare
        assertEquals(data.transactions.map { it.copy(id = 0) }, restored.transactions)
        assertEquals(data.userRules, restored.userRules)
        assertEquals(data.dismissedSuggestions, restored.dismissedSuggestions)
        assertEquals(data.hiddenSubscriptions, restored.hiddenSubscriptions)
        assertEquals(data.transactionTags, restored.transactionTags)
        assertEquals(data.statements.map { it.copy(id = 0) }, restored.statements)
        assertEquals(data.salaryRules, restored.salaryRules)
        assertEquals(data.salaryMonths, restored.salaryMonths)
        assertEquals(data.salaryAllocations, restored.salaryAllocations)
    }

    @Test
    fun oldBackupWithoutHiddenSubscriptions_stillRestores() {
        val old = BackupJson.write(data).replace("\"hiddenSubscriptions\"", "\"ignored\"")
        assertEquals(emptySet<String>(), BackupJson.read(old).hiddenSubscriptions)
    }

    @Test
    fun otherJson_isRejected() {
        val error = assertThrows(IllegalArgumentException::class.java) { BackupJson.read("""{"a": 1}""") }
        assertEquals("Fișierul nu e un backup Pungă.", error.message)
    }

    @Test
    fun notJsonAtAll_isRejected() {
        assertThrows(IllegalArgumentException::class.java) { BackupJson.read("data,tip,suma") }
    }

    @Test
    fun newerVersion_isRejected() {
        val newer = BackupJson.write(data).replace("\"version\": 1", "\"version\": 2")
        val error = assertThrows(IllegalArgumentException::class.java) { BackupJson.read(newer) }
        assertEquals(true, error.message!!.contains("versiune mai nouă"))
    }

    @Test
    fun brokenTransaction_isRejectedWithoutPartialData() {
        val broken = BackupJson.write(data).replace("\"REFUND\"", "\"CEVA\"")
        val error = assertThrows(IllegalArgumentException::class.java) { BackupJson.read(broken) }
        assertEquals("Fișierul de backup e incomplet sau stricat.", error.message)
    }
}