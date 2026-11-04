package com.danieltifui.punga.domain.repository

import androidx.room.withTransaction
import com.danieltifui.punga.data.local.PungaDatabase
import com.danieltifui.punga.data.local.StatementDao
import com.danieltifui.punga.data.local.StatementEntity
import com.danieltifui.punga.data.local.TagDao
import com.danieltifui.punga.data.local.TagEntity
import com.danieltifui.punga.data.local.TransactionDao
import com.danieltifui.punga.data.local.TransactionTagEntity
import com.danieltifui.punga.data.local.UserRuleDao
import com.danieltifui.punga.data.local.UserRuleEntity
import com.danieltifui.punga.data.local.toDomain
import com.danieltifui.punga.data.local.toEntity
import com.danieltifui.punga.domain.categorization.CategoryRule
import com.danieltifui.punga.domain.model.CategorySource
import com.danieltifui.punga.domain.model.StoredStatement
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.cleanTagNames
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.YearMonth
import javax.inject.Inject

class RoomTransactionRepository @Inject constructor(
    private val dao: TransactionDao,
    private val userRuleDao: UserRuleDao,
    private val tagDao: TagDao,
    private val statementDao: StatementDao,
    private val database: PungaDatabase
) : TransactionRepository {

    // Tranzacțiile, fiecare cu etichetele ei. Se actualizează când se schimbă oricare tabel.
    override fun observeTransactions(): Flow<List<Transaction>> =
        combine(dao.observeAll(), tagDao.observeTransactionTags()) { list, links ->
            val tagsById = links.groupBy({ it.transactionId }, { it.name })
            list.map { it.toDomain(tagsById[it.id].orEmpty()) }
        }

    override suspend fun importTransactions(items: List<Transaction>): Int {
        val results = dao.insertAll(items.map { it.toEntity() })
        return results.count { it != -1L }
    }

    override suspend fun setCategory(id: Long, category: String, applyToAll: Boolean) {
        val user = CategorySource.USER.name
        dao.updateCategory(id, category, user)
        if (!applyToAll) return

        val merchant = dao.getMerchant(id) ?: return
        val keyword = merchant.trim().lowercase()
        userRuleDao.upsert(UserRuleEntity(keyword, category))

        // Corectăm și tranzacțiile existente cu același comerciant,
        // dar nu atingem pe cele pe care utilizatorul le-a setat deja manual.
        dao.getAll()
            .filter { it.merchant.trim().lowercase() == keyword && it.categorySource != user }
            .forEach { dao.updateCategory(it.id, category, user) }
    }

    override suspend fun setNote(id: Long, note: String?) {
        dao.updateNote(id, note)
    }

    override suspend fun setTags(id: Long, tags: List<String>) {
        val names = cleanTagNames(tags)
        // Totul sau nimic: legăturile vechi dispar și apar cele noi
        database.withTransaction {
            tagDao.clearLinks(id)
            val links = names.map { name ->
                val tagId = tagDao.findByName(name)?.id ?: tagDao.insertTag(TagEntity(name = name))
                TransactionTagEntity(transactionId = id, tagId = tagId)
            }
            tagDao.insertLinks(links)
            tagDao.deleteUnusedTags()
        }
    }

    override fun observeTagNames(): Flow<List<String>> =
        tagDao.observeTags().map { list -> list.map { it.name } }

    override suspend fun deleteTag(name: String) {
        tagDao.findByName(name)?.let { tagDao.deleteTag(it.id) }
    }

    override suspend fun getUserRules(): List<CategoryRule> =
        userRuleDao.getAll().map { CategoryRule(it.keyword, it.category) }

    override suspend fun getUncategorizedMerchants(): List<String> =
        dao.getUncategorizedMerchants()

    override suspend fun applyAiCategory(merchant: String, category: String) {
        dao.setCategoryForMerchant(merchant, category, CategorySource.AI.name)
    }

    override fun observeUserRules(): Flow<List<CategoryRule>> =
        userRuleDao.observeAll().map { list -> list.map { CategoryRule(it.keyword, it.category) } }

    override suspend fun addUserRule(keyword: String, category: String) {
        userRuleDao.upsert(UserRuleEntity(keyword.trim().lowercase(), category))
    }

    override suspend fun deleteUserRule(keyword: String) {
        userRuleDao.delete(keyword)
    }

    override suspend fun deleteMonth(month: YearMonth) {
        dao.deleteBetween(month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay())
        // Legăturile au dispărut odată cu tranzacțiile; etichetele rămase goale le ștergem
        tagDao.deleteUnusedTags()
        // Și textul extrasului: la reimport se salvează din nou
        statementDao.deleteMonth(month.toString())
    }

    override suspend fun saveStatement(month: YearMonth, fileName: String?, rawText: String) {
        statementDao.upsert(
            StatementEntity(
                month = month.toString(),
                importedAtMillis = System.currentTimeMillis(),
                fileName = fileName,
                rawText = rawText
            )
        )
    }

    override suspend fun getStatements(): List<StoredStatement> =
        statementDao.getAll().mapNotNull { s ->
            runCatching { YearMonth.parse(s.month) }.getOrNull()
                ?.let { StoredStatement(it, s.fileName, s.rawText) }
        }

    override fun observeStatementCount(): Flow<Int> = statementDao.observeCount()

    override suspend fun replaceMonth(month: YearMonth, items: List<Transaction>) {
        database.withTransaction {
            // Legăturile cu etichetele dispar odată cu tranzacțiile (CASCADE); etichetele rămân deocamdată
            dao.deleteBetween(month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay())
            // insertAll întoarce id-urile noi în ordinea listei (-1 = sărită ca duplicat)
            val ids = dao.insertAll(items.map { it.toEntity() })
            val links = items.zip(ids)
                .filter { (_, id) -> id != -1L }
                .flatMap { (tx, id) ->
                    cleanTagNames(tx.tags).map { name ->
                        val tagId = tagDao.findByName(name)?.id ?: tagDao.insertTag(TagEntity(name = name))
                        TransactionTagEntity(transactionId = id, tagId = tagId)
                    }
                }
            tagDao.insertLinks(links)
            tagDao.deleteUnusedTags()
        }
    }

}