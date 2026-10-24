package com.danieltifui.punga.ui.importing

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.danieltifui.punga.domain.categorization.DefaultCategoryRules
import com.danieltifui.punga.domain.model.CategorySource
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType
import java.time.format.DateTimeFormatter

private val dateFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy")

@Composable
fun ImportScreen(
    modifier: Modifier = Modifier,
    viewModel: ImportViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selected by remember { mutableStateOf<Transaction?>(null) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importPdf(uri) }

    Column(modifier = modifier.padding(16.dp)) {
        Button(
            onClick = { picker.launch(arrayOf("application/pdf")) },
            enabled = !state.isLoading
        ) { Text("Importă extras") }

        Spacer(Modifier.height(12.dp))

        if (state.isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (state.aiRunning) {
            Text("Categorizez cu AI… poate dura jumătate de minut.")
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }

        state.errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        state.lastImport?.let { r ->
            Text("Importate ${r.newCount} tranzacții noi din ${r.totalCount}.")
            Text(
                if (r.totalsMatch) "Totalul se potrivește cu extrasul"
                else "Atenție: totalul nu se potrivește cu extrasul",
                color = if (r.totalsMatch) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.error
            )
            r.aiCategorized?.let { n ->
                if (n > 0) Text("AI a categorizat $n comercianți noi. Verifică-i și corectează dacă e cazul.")
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("${state.transactions.size} tranzacții în bază", style = MaterialTheme.typography.labelLarge)

        LazyColumn {
            items(state.transactions, key = { it.id }) { tx ->
                TransactionRow(tx, onClick = { selected = tx })
                HorizontalDivider()
            }
        }
    }
    selected?.let { tx ->
        val key = tx.merchant.trim().lowercase()
        CategorySheet(
            tx = tx,
            sameMerchantCount = state.transactions.count { it.merchant.trim().lowercase() == key },
            onSelect = { category, applyToAll ->
                viewModel.changeCategory(tx.id, category, applyToAll)
                selected = null
            },
            onDismiss = { selected = null }
        )
    }
}

@Composable
private fun TransactionRow(tx: Transaction, onClick: () -> Unit) {
    val sign = if (tx.type == TransactionType.INCOME) "+" else "-"
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(tx.merchant, fontWeight = FontWeight.Medium, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${tx.date.format(dateFormat)} · ${tx.category ?: "Necategorizată"}",
                    style = MaterialTheme.typography.bodySmall
                )
                if (tx.categorySource == CategorySource.AI) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "AI",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
        }
        Text(
            "$sign${tx.amount.format()} lei",
            fontWeight = FontWeight.Bold,
            color = if (tx.type == TransactionType.INCOME) MaterialTheme.colorScheme.tertiary
            else MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CategorySheet(
    tx: Transaction,
    sameMerchantCount: Int,
    onSelect: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var applyToAll by remember { mutableStateOf(true) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Text(tx.merchant, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${tx.amount.format()} lei · ${tx.date.format(dateFormat)}", style = MaterialTheme.typography.bodySmall)

            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Aplică pentru toate plățile de la acest comerciant", fontWeight = FontWeight.Medium)
                    Text(
                        "$sameMerchantCount tranzacții. Se salvează o regulă pentru importurile viitoare.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(checked = applyToAll, onCheckedChange = { applyToAll = it })
            }

            Spacer(Modifier.height(16.dp))
            Text("Alege categoria", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DefaultCategoryRules.categories.forEach { category ->
                    FilterChip(
                        selected = tx.category == category,
                        onClick = { onSelect(category, applyToAll) },
                        label = { Text(category) }
                    )
                }
            }
        }
    }
}