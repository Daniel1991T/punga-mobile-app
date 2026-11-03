package com.danieltifui.punga.domain.repository

import com.danieltifui.punga.data.local.TransactionDao
import com.danieltifui.punga.data.local.UserRuleDao
import com.danieltifui.punga.data.local.UserRuleEntity
import com.danieltifui.punga.data.local.toDomain
import com.danieltifui.punga.data.local.toEntity
import com.danieltifui.punga.domain.categorization.CategoryRule
import com.danieltifui.punga.domain.model.CategorySource
import com.danieltifui.punga.domain.model.Transaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.YearMonth
import javax.inject.Inject

class RoomTransactionRepository @Inject constructor(
    private val dao: TransactionDao,
    private val userRuleDao: UserRuleDao
) : TransactionRepository {

    override fun observeTransactions(): Flow<List<Transaction>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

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
    }

}