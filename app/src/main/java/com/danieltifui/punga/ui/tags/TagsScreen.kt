package com.danieltifui.punga.ui.tags

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.isCredit
import com.danieltifui.punga.domain.summary.TagTotal
import com.danieltifui.punga.ui.format.transactionsText
import com.danieltifui.punga.ui.theme.PungaType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ro: Locale = Locale.forLanguageTag("ro-RO")

@Composable
fun TagsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TagsViewModel = hiltViewModel()
) {
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    var open by rememberSaveable { mutableStateOf<String?>(null) }       // eticheta desfăcută
    var toDelete by remember { mutableStateOf<String?>(null) }           // eticheta de confirmat
    BackHandler(onBack = onBack)

    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().height(64.dp).padding(start = 4.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Înapoi") }
            Text("Etichete", style = PungaType.titleLg)
        }

        if (tags.isEmpty()) {
            Text(
                "Nu ai încă etichete. Deschide o tranzacție și adaugă una, de exemplu „Vacanță Grecia”: " +
                        "aici vei vedea cât ai cheltuit pe ea, din toate categoriile.",
                style = PungaType.body, color = colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 32.dp)
            )
            return@Column
        }

        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(tags, key = { it.name }) { tag ->
                TagCard(
                    tag = tag,
                    expanded = open == tag.name,
                    onToggle = { open = if (open == tag.name) null else tag.name },
                    onDelete = { toDelete = tag.name }
                )
            }
            item {
                Text(
                    "Totalul unei etichete înseamnă plăți minus retururi, fără transferuri, din toate lunile.",
                    style = PungaType.caption, color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )
            }
        }
    }

    toDelete?.let { name ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Ștergi eticheta?") },
            text = { Text("„$name” dispare de pe toate tranzacțiile. Tranzacțiile rămân neschimbate.") },
            confirmButton = { TextButton(onClick = { viewModel.delete(name); toDelete = null }) { Text("Șterge") } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Anulează") } }
        )
    }
}

@Composable
private fun TagCard(tag: TagTotal, expanded: Boolean, onToggle: () -> Unit, onDelete: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onToggle)
                .heightIn(min = 72.dp).padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Rounded.Sell, null, tint = colors.primary)
            Column(Modifier.weight(1f)) {
                Text(tag.name, style = PungaType.body.copy(fontWeight = FontWeight.Bold))
                Text(
                    "${transactionsText(tag.transactions.size)} · ${periodText(tag.from, tag.to)}",
                    style = PungaType.bodySm, color = colors.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(tag.spent.format(), style = PungaType.amountMd)
                Text("lei", style = PungaType.caption, color = colors.onSurfaceVariant)
            }
            Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = colors.onSurfaceVariant)
        }
        if (expanded) {
            HorizontalDivider(color = colors.outlineVariant)
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp)) {
                tag.transactions.forEach { TagTransactionRow(it) }
                TextButton(onClick = onDelete, modifier = Modifier.align(Alignment.End)) {
                    Icon(Icons.Rounded.DeleteOutline, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Șterge eticheta")
                }
            }
        }
    }
}

// Un rând simplu: dată, comerciant, sumă cu semn
@Composable
private fun TagTransactionRow(tx: Transaction) {
    val colors = MaterialTheme.colorScheme
    val credit = tx.type.isCredit
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            tx.date.format(DateTimeFormatter.ofPattern("d MMM", ro)),
            style = PungaType.bodySm, color = colors.onSurfaceVariant,
            modifier = Modifier.width(52.dp)
        )
        Column(Modifier.weight(1f)) {
            Text(tx.merchant, style = PungaType.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
            tx.category?.let { Text(it, style = PungaType.caption, color = colors.onSurfaceVariant) }
        }
        Text(
            (if (credit) "+" else "−") + tx.amount.format(),
            style = PungaType.amountRow,
            color = if (credit) colors.tertiary else colors.onSurface
        )
    }
}

// „3 aug 2026” sau „3 aug – 10 aug 2026” sau „28 dec 2025 – 4 ian 2026”
private fun periodText(from: LocalDate, to: LocalDate): String {
    val day = DateTimeFormatter.ofPattern("d MMM", ro)
    val full = DateTimeFormatter.ofPattern("d MMM yyyy", ro)
    return when {
        from == to -> from.format(full)
        from.year == to.year -> "${from.format(day)} – ${to.format(full)}"
        else -> "${from.format(full)} – ${to.format(full)}"
    }
}
