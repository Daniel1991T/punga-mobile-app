package com.danieltifui.punga.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {

    // Toate legăturile, cu numele etichetei: din ele construim Transaction.tags
    @Query(
        "SELECT tt.transactionId AS transactionId, t.name AS name " +
                "FROM transaction_tags tt JOIN tags t ON t.id = tt.tagId ORDER BY t.name"
    )
    fun observeTransactionTags(): Flow<List<TransactionTagName>>

    @Query("SELECT * FROM tags ORDER BY name")
    fun observeTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags")
    suspend fun getTags(): List<TagEntity>

    @Query("SELECT tt.transactionId AS transactionId, t.name AS name FROM transaction_tags tt JOIN tags t ON t.id = tt.tagId")
    suspend fun getTransactionTags(): List<TransactionTagName>

    // „vacanță grecia” și „Vacanță Grecia” sunt aceeași etichetă
    @Query("SELECT * FROM tags WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findByName(name: String): TagEntity?

    @Insert
    suspend fun insertTag(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLinks(links: List<TransactionTagEntity>)

    @Query("DELETE FROM transaction_tags WHERE transactionId = :transactionId")
    suspend fun clearLinks(transactionId: Long)

    // Etichetele rămase fără nicio tranzacție nu mai au rost
    @Query("DELETE FROM tags WHERE id NOT IN (SELECT DISTINCT tagId FROM transaction_tags)")
    suspend fun deleteUnusedTags()

    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun deleteTag(id: Long)

    @Query("DELETE FROM tags")
    suspend fun deleteAllTags()
}
