package com.danieltifui.punga.data.backup

import com.danieltifui.punga.data.local.SalaryAllocationEntity
import com.danieltifui.punga.data.local.SalaryMonthEntity
import com.danieltifui.punga.data.local.SalaryRuleEntity
import com.danieltifui.punga.data.local.StatementEntity
import com.danieltifui.punga.data.local.TransactionEntity
import com.danieltifui.punga.data.local.UserRuleEntity
import com.danieltifui.punga.domain.model.CategorySource
import com.danieltifui.punga.domain.model.TransactionType
import com.danieltifui.punga.domain.salary.SplitKind
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

// Tot ce intră într-un backup: tranzacțiile, regulile tale și sugestiile refuzate
data class BackupData(
    val transactions: List<TransactionEntity>,
    val userRules: List<UserRuleEntity>,
    val dismissedSuggestions: Set<String>,
    val hiddenSubscriptions: Set<String> = emptySet(),
    // Etichetele, după poziția tranzacției în listă (id-urile se schimbă la restaurare)
    val transactionTags: Map<Int, List<String>> = emptyMap(),
    // Textul brut al extraselor, pentru reprocesare (lipsește în backup-urile vechi)
    val statements: List<StatementEntity> = emptyList(),
    // Împărțirea salariului (lipsește în backup-urile vechi)
    val salaryRules: List<SalaryRuleEntity> = emptyList(),
    val salaryMonths: List<SalaryMonthEntity> = emptyList(),
    val salaryAllocations: List<SalaryAllocationEntity> = emptyList()
)

// Fișierul de backup e JSON lizibil, independent de structura bazei de date:
// se poate restaura și după ce schimbăm tabelele într-o versiune viitoare.
object BackupJson {

    private const val FORMAT = "punga-backup"
    private const val VERSION = 1

    fun write(data: BackupData, createdAt: LocalDateTime = LocalDateTime.now()): String {
        val transactions = JSONArray()
        data.transactions.forEachIndexed { index, tx ->
            val tags = data.transactionTags[index].orEmpty()
            transactions.put(
                JSONObject()
                    .put("date", LocalDate.ofEpochDay(tx.epochDay).toString())
                    .put("type", tx.type)
                    .put("amountMinor", tx.amountMinor)
                    .put("currency", tx.currency)
                    .put("merchant", tx.merchant)
                    .put("operationId", tx.operationId ?: JSONObject.NULL)
                    .put("category", tx.category ?: JSONObject.NULL)
                    .put("categorySource", tx.categorySource ?: JSONObject.NULL)
                    .put("note", tx.note ?: JSONObject.NULL)
                    .apply { if (tags.isNotEmpty()) put("tags", JSONArray(tags)) }
            )
        }
        val rules = JSONArray()
        data.userRules.forEach { rules.put(JSONObject().put("keyword", it.keyword).put("category", it.category)) }

        return JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("createdAt", createdAt.toString())
            .put("transactions", transactions)
            .put("userRules", rules)
            .put("dismissedSuggestions", JSONArray(data.dismissedSuggestions.sorted()))
            .put("hiddenSubscriptions", JSONArray(data.hiddenSubscriptions.sorted()))
            .put("statements", JSONArray().apply {
                data.statements.forEach { s ->
                    put(
                        JSONObject()
                            .put("month", s.month)
                            .put("importedAtMillis", s.importedAtMillis)
                            .put("fileName", s.fileName ?: JSONObject.NULL)
                            .put("rawText", s.rawText)
                    )
                }
            })
            .put("salary", JSONObject()
                .put("rules", JSONArray().apply {
                    data.salaryRules.forEach { r ->
                        put(JSONObject().put("name", r.name).put("kind", r.kind).put("value", r.value).put("position", r.position))
                    }
                })
                .put("months", JSONArray().apply {
                    data.salaryMonths.forEach { m ->
                        put(JSONObject()
                            .put("month", m.month)
                            .put("incomeMinor", m.incomeMinor)
                            .put("allocations", JSONArray().apply {
                                data.salaryAllocations.filter { it.month == m.month }.forEach { a ->
                                    put(JSONObject()
                                        .put("name", a.name)
                                        .put("amountMinor", a.amountMinor)
                                        .put("ruleKind", a.ruleKind ?: JSONObject.NULL)
                                        .put("ruleValue", a.ruleValue ?: JSONObject.NULL)
                                        .put("edited", a.edited)
                                        .put("position", a.position))
                                }
                            }))
                    }
                }))
            .toString(2)
    }

    // Aruncă IllegalArgumentException cu un mesaj pe înțeles dacă fișierul nu e un backup Pungă valid
    fun read(text: String): BackupData {
        val root = runCatching { JSONObject(text) }
            .getOrElse { throw IllegalArgumentException("Fișierul nu e un backup Pungă.") }
        require(root.optString("format") == FORMAT) { "Fișierul nu e un backup Pungă." }
        require(root.optInt("version") in 1..VERSION) {
            "Backup-ul e făcut cu o versiune mai nouă a aplicației. Actualizează Pungă și încearcă din nou."
        }

        // Orice câmp lipsă sau greșit înseamnă fișier stricat: nu restaurăm nimic din el
        return try {
            parse(root)
        } catch (e: Exception) {
            throw IllegalArgumentException("Fișierul de backup e incomplet sau stricat.", e)
        }
    }

    private fun parse(root: JSONObject): BackupData {
        val objects = root.getJSONArray("transactions").objects()
        val transactions = objects.map { o ->
            TransactionEntity(
                epochDay = LocalDate.parse(o.getString("date")).toEpochDay(),
                type = TransactionType.valueOf(o.getString("type")).name,
                amountMinor = o.getLong("amountMinor"),
                currency = o.getString("currency"),
                merchant = o.getString("merchant"),
                operationId = o.stringOrNull("operationId"),
                category = o.stringOrNull("category"),
                categorySource = o.stringOrNull("categorySource")?.let { CategorySource.valueOf(it).name },
                note = o.stringOrNull("note")
            )
        }
        val rules = root.getJSONArray("userRules").objects().map {
            UserRuleEntity(it.getString("keyword"), it.getString("category"))
        }
        val salary = root.optJSONObject("salary")
        val salaryMonths = salary?.optJSONArray("months")?.objects().orEmpty()
            .map { YearMonth.parse(it.getString("month")).toString() to it }
        // Etichetele lipsesc în backup-urile vechi și la tranzacțiile fără etichete
        val tags = objects.withIndex()
            .associate { (index, o) -> index to o.stringSet("tags").toList() }
            .filterValues { it.isNotEmpty() }
        return BackupData(
            transactions = transactions,
            userRules = rules,
            dismissedSuggestions = root.stringSet("dismissedSuggestions"),
            hiddenSubscriptions = root.stringSet("hiddenSubscriptions"),   // lipsește în backup-urile vechi
            transactionTags = tags,
            statements = root.optJSONArray("statements")?.objects().orEmpty().map {
                StatementEntity(
                    month = YearMonth.parse(it.getString("month")).toString(),
                    importedAtMillis = it.getLong("importedAtMillis"),
                    fileName = it.stringOrNull("fileName"),
                    rawText = it.getString("rawText")
                )
            },
            salaryRules = salary?.optJSONArray("rules")?.objects().orEmpty().map {
                SalaryRuleEntity(
                    name = it.getString("name"),
                    kind = SplitKind.valueOf(it.getString("kind")).name,
                    value = it.getLong("value"),
                    position = it.getInt("position")
                )
            },
            salaryMonths = salaryMonths.map { (month, o) -> SalaryMonthEntity(month, o.getLong("incomeMinor")) },
            salaryAllocations = salaryMonths.flatMap { (month, o) ->
                o.getJSONArray("allocations").objects().map { a ->
                    SalaryAllocationEntity(
                        month = month,
                        name = a.getString("name"),
                        amountMinor = a.getLong("amountMinor"),
                        ruleKind = a.stringOrNull("ruleKind")?.let { SplitKind.valueOf(it).name },
                        ruleValue = if (a.has("ruleValue") && !a.isNull("ruleValue")) a.getLong("ruleValue") else null,
                        edited = a.optBoolean("edited"),
                        position = a.getInt("position")
                    )
                }
            }
        )
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

    // O listă de texte opțională: lipsă = mulțime goală
    private fun JSONObject.stringSet(key: String): Set<String> =
        optJSONArray(key)?.let { array -> (0 until array.length()).map { array.getString(it) }.toSet() }.orEmpty()

    private fun JSONObject.stringOrNull(key: String): String? =
        if (!has(key) || isNull(key)) null else getString(key)
}