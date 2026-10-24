package com.danieltifui.punga.ui.summary

import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.danieltifui.punga.domain.summary.CategoryTotal
import com.danieltifui.punga.ui.theme.categoryColor
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val monthFormat = DateTimeFormatter.ofPattern("LLLL yyyy", Locale.forLanguageTag("ro-RO"))

private fun YearMonth.label(): String =
    format(monthFormat).replaceFirstChar { it.uppercase() }

@Composable
fun SummaryScreen(
    modifier: Modifier = Modifier,
    viewModel: SummaryViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    val summary = state.summary
    val selected = state.selected

    if (summary == null || selected == null || state.months.isEmpty()) {
        Box(modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text("Nu ai încă tranzacții. Importă un extras.")
        }
        return
    }

    // months e sortată descrescător: indexul mai mare = lună mai veche
    val index = state.months.indexOf(selected)
    val older = state.months.getOrNull(index + 1)
    val newer = state.months.getOrNull(index - 1)

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Ștergi ${selected.label()}?") },
            text = { Text("Se șterg toate tranzacțiile din această lună, inclusiv corecțiile tale de categorie. Poți reimporta extrasul oricând.") },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteMonth(selected); confirmDelete = false }) { Text("Șterge") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Anulează") }
            }
        )
    }

    LazyColumn(modifier.padding(horizontal = 16.dp)) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { older?.let(viewModel::selectMonth) }, enabled = older != null) {
                    Text("‹", style = MaterialTheme.typography.headlineMedium)
                }
                Text(
                    selected.label(),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { newer?.let(viewModel::selectMonth) }, enabled = newer != null) {
                    Text("›", style = MaterialTheme.typography.headlineMedium)
                }
            }
            TextButton(onClick = { confirmDelete = true }) { Text("Șterge luna") }
            Spacer(Modifier.height(8.dp))
            Text("Venituri: +${summary.income.format()} lei", color = MaterialTheme.colorScheme.tertiary)
            Text(
                "Cheltuieli: -${summary.expenses.format()} lei",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(16.dp))
        }
        items(summary.byCategory, key = { it.category }) { item ->
            CategoryRow(item)
        }
    }
}

@Composable
private fun CategoryRow(item: CategoryTotal) {
    val countLabel = if (item.count == 1) "tranzacție" else "tranzacții"
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(item.category, fontWeight = FontWeight.Medium)
                Text(
                    "${item.count} $countLabel · ${String.format(Locale.US, "%.1f", item.percent)}%",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text("${item.total.format()} lei", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier.fillMaxWidth().height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                Modifier.fillMaxWidth((item.percent / 100.0).toFloat().coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(categoryColor(item.category))
            )
        }
    }
}