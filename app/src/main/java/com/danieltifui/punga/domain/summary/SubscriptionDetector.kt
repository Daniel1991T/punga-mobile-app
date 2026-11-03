package com.danieltifui.punga.domain.summary

import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.abs

data class Subscription(
    val key: String,               // cheia comerciantului („google youtubepremium”): stabilă între luni
    val name: String,
    val category: String?,
    val amount: Money,             // ultima plată
    val usualAmount: Money,        // suma obișnuită
    val lastDate: LocalDate,
    val higherThanUsual: Boolean
)

object SubscriptionDetector {

    private const val TOLERANCE = 0.05          // sume „la fel”: ±5%
    private const val RAISE = 1.15              // peste +15% față de obișnuit = de verificat
    private const val ACTIVE_DAYS = 45L         // fără plată mai mult de atât = oprit

    // Aici sunt mutări de bani sau taxe, nu abonamente
    // Mutări de bani, taxe și cheltuieli obișnuite care se repetă, dar nu sunt abonamente
    private val IGNORED_CATEGORIES = setOf(
        "Transferuri", "Transferuri Revolut", "Extragere numerar", "Comision cont",
        "Combustibil", "Cheltuieli mașină",
        "Clinică", "Farmacie",
        "Supermarket", "Magazine locale", "Restaurant",
        "Haine și sport", "Mobilă", "Cărți și cultură",
        "Bolt (curse)"
    )

    // Cuvinte din numele comerciantului care nu spun nimic (țară, plată online etc.)
    private val NOISE = setOf("rou", "irl", "www", "com", "helppay", "payu", "gbr", "usa")
    private val SEPARATORS = Regex("[^\\p{L}\\p{N}]+")

    fun detect(all: List<Transaction>): List<Subscription> {
        val spending = all.filter {
            it.type == TransactionType.EXPENSE && it.category !in IGNORED_CATEGORIES
        }
        val lastDataDate = spending.maxOfOrNull { it.date } ?: return emptyList()

        return spending
            .groupBy { keyOf(it.merchant) }
            .filterKeys { it.isNotEmpty() }
            .mapNotNull { (key, list) -> analyze(key, list, lastDataDate) }
            .sortedByDescending { it.amount.minorUnits }
    }

    private fun analyze(key: String, list: List<Transaction>, lastDataDate: LocalDate): Subscription? {
        val sorted = list.sortedBy { it.date }
        val months = sorted.map { YearMonth.from(it.date) }.distinct()
        if (months.size < 2) return null
        // Foarte multe plăți pe lună: cumpărături obișnuite, nu abonament
        if (sorted.size > months.size * 4) return null

        // Grupul de plăți cu sume apropiate care acoperă cele mai multe luni (apoi cele mai multe plăți).
        // Plățile mici de verificare (1,50 lei) nu mai strică, pentru că nu acoperă mai multe luni.
        val cluster = sorted
            .map { base ->
                sorted.filter { abs(it.amount.minorUnits - base.amount.minorUnits) <= base.amount.minorUnits * TOLERANCE }
            }
            .maxWithOrNull(compareBy({ monthsOf(it) }, { it.size })) ?: return null
        val clusterMonths = monthsOf(cluster)
        // Plata recurentă apare cel mult de două ori pe lună, în cel puțin două luni
        if (clusterMonths < 2 || cluster.size > clusterMonths * 2) return null

        // Suma obișnuită: mediana grupului
        val usualAmount = cluster.map { it.amount.minorUnits }.sorted()[cluster.size / 2]

        // Ultima plată apropiată de suma obișnuită (±40%): prinde și facturile care cresc încet
        val last = sorted
            .filter { it.amount.minorUnits in (usualAmount * 0.6).toLong()..(usualAmount * 1.6).toLong() }
            .maxByOrNull { it.date } ?: return null
        if (ChronoUnit.DAYS.between(last.date, lastDataDate) > ACTIVE_DAYS) return null

        return Subscription(
            key = key,
            name = key.split(" ").joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } },
            category = last.category,
            amount = last.amount,
            usualAmount = Money(usualAmount),
            lastDate = last.date,
            higherThanUsual = last.amount.minorUnits > usualAmount * RAISE
        )
    }
    private fun monthsOf(list: List<Transaction>): Int =
        list.map { YearMonth.from(it.date) }.distinct().size

    // „GOOGLE *YouTubePremium g.co/helppay# GBR” -> „google youtubepremium”
    internal fun keyOf(merchant: String): String {
        val words = merchant.lowercase()
            .substringBefore(" orig:")
            .split(SEPARATORS)
            .filter { it.length > 2 && it.none(Char::isDigit) && it !in NOISE }
        val deduped = mutableListOf<String>()
        for (word in words) if (deduped.lastOrNull() != word) deduped.add(word)
        return deduped.take(2).joinToString(" ")
    }
}