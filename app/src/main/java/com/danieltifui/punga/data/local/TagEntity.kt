package com.danieltifui.punga.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// O etichetă pusă de utilizator: „Vacanță Grecia”, „Renovare baie”. Numele e unic.
@Entity(
    tableName = "tags",
    indices = [Index(value = ["name"], unique = true)]
)
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)

// Legătura tranzacție ↔ etichetă (o tranzacție poate avea mai multe etichete).
// Dacă se șterge tranzacția sau eticheta, legătura dispare singură (CASCADE).
@Entity(
    tableName = "transaction_tags",
    primaryKeys = ["transactionId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["tagId"])]
)
data class TransactionTagEntity(
    val transactionId: Long,
    val tagId: Long
)

// Rezultatul unui JOIN: numele etichetei pentru o tranzacție
data class TransactionTagName(
    val transactionId: Long,
    val name: String
)
