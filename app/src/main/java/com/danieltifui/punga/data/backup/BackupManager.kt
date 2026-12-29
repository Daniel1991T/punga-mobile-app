package com.danieltifui.punga.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.danieltifui.punga.data.local.PungaDatabase
import com.danieltifui.punga.data.local.SalaryDao
import com.danieltifui.punga.data.local.StatementDao
import com.danieltifui.punga.data.local.TagDao
import com.danieltifui.punga.data.local.TagEntity
import com.danieltifui.punga.data.local.TransactionDao
import com.danieltifui.punga.data.local.TransactionTagEntity
import com.danieltifui.punga.data.local.UserRuleDao
import com.danieltifui.punga.data.settings.SettingsStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

// Câte lucruri au intrat în backup sau au fost restaurate
data class BackupSummary(val transactions: Int, val rules: Int)

// Salvează și restaurează toate datele aplicației într-un fișier ales de utilizator
@Singleton
class BackupManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: PungaDatabase,
    private val transactionDao: TransactionDao,
    private val userRuleDao: UserRuleDao,
    private val tagDao: TagDao,
    private val statementDao: StatementDao,
    private val salaryDao: SalaryDao,
    private val settings: SettingsStore
) {

    suspend fun export(uri: Uri): BackupSummary = withContext(Dispatchers.IO) {
        val transactions = transactionDao.getAll()
        // Id-ul tranzacției → etichetele ei; în fișier le legăm de poziția în listă
        val tagsById = tagDao.getTransactionTags().groupBy({ it.transactionId }, { it.name })
        val data = BackupData(
            transactions = transactions,
            userRules = userRuleDao.getAll(),
            dismissedSuggestions = settings.dismissedSuggestions.value,
            hiddenSubscriptions = settings.hiddenSubscriptions.value,
            transactionTags = transactions.withIndex()
                .mapNotNull { (index, tx) -> tagsById[tx.id]?.let { index to it } }
                .toMap(),
            statements = statementDao.getAll(),
            salaryRules = salaryDao.getRules(),
            salaryMonths = salaryDao.getMonths(),
            salaryAllocations = salaryDao.getAllocations()
        )
        val out = context.contentResolver.openOutputStream(uri) ?: error("Nu pot scrie fișierul.")
        out.use { it.write(BackupJson.write(data).toByteArray(Charsets.UTF_8)) }
        BackupSummary(data.transactions.size, data.userRules.size)
    }

    // Înlocuiește toate datele cu cele din backup. Fișierul e citit și verificat complet
    // înainte să atingem baza de date: un fișier stricat nu șterge nimic.
    suspend fun restore(uri: Uri): BackupSummary = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri) ?: error("Nu pot deschide fișierul.")
        val data = BackupJson.read(input.use { it.readBytes().toString(Charsets.UTF_8) })

        // Totul sau nimic: dacă ceva eșuează la mijloc, baza rămâne cum era
        database.withTransaction {
            transactionDao.deleteAll()          // legăturile cu etichetele dispar odată cu ele
            tagDao.deleteAllTags()
            userRuleDao.deleteAll()
            // insertAll întoarce id-urile noi în aceeași ordine ca lista
            val newIds = transactionDao.insertAll(data.transactions.map { it.copy(id = 0) })
            userRuleDao.insertAll(data.userRules)

            val tagIds = mutableMapOf<String, Long>()
            val links = data.transactionTags.flatMap { (index, names) ->
                val transactionId = newIds.getOrNull(index)?.takeIf { it != -1L } ?: return@flatMap emptyList()
                names.map { name ->
                    val tagId = tagIds.getOrPut(name.lowercase()) { tagDao.insertTag(TagEntity(name = name)) }
                    TransactionTagEntity(transactionId, tagId)
                }
            }
            tagDao.insertLinks(links)

            statementDao.deleteAll()
            statementDao.insertAll(data.statements.map { it.copy(id = 0) })

            salaryDao.deleteAllRules()
            salaryDao.deleteAllMonths()          // împărțirile lunilor dispar odată cu ele
            salaryDao.insertRules(data.salaryRules.map { it.copy(id = 0) })
            salaryDao.insertMonths(data.salaryMonths)
            salaryDao.insertAllocations(data.salaryAllocations.map { it.copy(id = 0) })
        }
        settings.setDismissedSuggestions(data.dismissedSuggestions)
        settings.setHiddenSubscriptions(data.hiddenSubscriptions)
        BackupSummary(data.transactions.size, data.userRules.size)
    }
}