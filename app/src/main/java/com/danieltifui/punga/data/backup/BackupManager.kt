package com.danieltifui.punga.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.danieltifui.punga.data.local.PungaDatabase
import com.danieltifui.punga.data.local.TransactionDao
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
    private val settings: SettingsStore
) {

    suspend fun export(uri: Uri): BackupSummary = withContext(Dispatchers.IO) {
        val data = BackupData(
            transactions = transactionDao.getAll(),
            userRules = userRuleDao.getAll(),
            dismissedSuggestions = settings.dismissedSuggestions.value,
            hiddenSubscriptions = settings.hiddenSubscriptions.value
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
            transactionDao.deleteAll()
            userRuleDao.deleteAll()
            transactionDao.insertAll(data.transactions.map { it.copy(id = 0) })
            userRuleDao.insertAll(data.userRules)
        }
        settings.setDismissedSuggestions(data.dismissedSuggestions)
        settings.setHiddenSubscriptions(data.hiddenSubscriptions)
        BackupSummary(data.transactions.size, data.userRules.size)
    }
}