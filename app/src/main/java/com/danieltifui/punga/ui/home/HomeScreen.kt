package com.danieltifui.punga.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.danieltifui.punga.domain.summary.CategoryTotal
import com.danieltifui.punga.domain.summary.SpendingSummary
import com.danieltifui.punga.ui.components.categoryIcon
import com.danieltifui.punga.ui.format.formatSigned
import com.danieltifui.punga.ui.format.percentText
import com.danieltifui.punga.ui.importing.ImportViewModel
import com.danieltifui.punga.ui.summary.SummaryViewModel
import com.danieltifui.punga.ui.theme.LocalPunga
import com.danieltifui.punga.ui.theme.Manrope
import com.danieltifui.punga.ui.theme.PungaType
import com.danieltifui.punga.ui.theme.categoryColor
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ro: Locale = Locale.forLanguageTag("ro-RO")

private fun YearMonth.label(): String =
    format(DateTimeFormatter.ofPattern("LLLL yyyy", ro)).replaceFirstChar { it.uppercase() }

private fun YearMonth.monthName(): String =
    format(DateTimeFormatter.ofPattern("LLLL", ro))

@Composable
fun HomeScreen(
    onOpenTransactions: () -> Unit,
    modifier: Modifier = Modifier,
    summaryViewModel: SummaryViewModel = hiltViewModel(),
    importViewModel: ImportViewModel = hiltViewModel()
) {
    val state by summaryViewModel.state.collectAsStateWithLifecycle()
    val importState by importViewModel.uiState.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    var showMonthList by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) importViewModel.importPdf(uri) }

    val summary = state.summary
    val selected = state.selected
    val busy = importState.isLoading || importState.aiRunning

    Column(modifier.fillMaxSize()) {

        // Bara de sus: numele aplicației + căutare
        Row(
            Modifier.fillMaxWidth().height(64.dp).padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Pungă",
                modifier = Modifier.weight(1f),
                style = PungaType.titleLg.copy(fontFamily = Manrope, fontWeight = FontWeight(800)),
                color = colors.primary
            )
            IconButton(onClick = onOpenTransactions) {
                Icon(Icons.Rounded.Search, contentDescription = "Caută în tranzacții")
            }
        }

        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (summary != null && selected != null) {
                val index = state.months.indexOf(selected)
                val older = state.months.getOrNull(index + 1)
                val newer = state.months.getOrNull(index - 1)

                item {
                    MonthSelector(
                        label = selected.label(),
                        canGoBack = older != null,
                        canGoForward = newer != null,
                        onBack = { older?.let(summaryViewModel::selectMonth) },
                        onForward = { newer?.let(summaryViewModel::selectMonth) },
                        onLabelClick = { showMonthList = true }
                    )
                }
                item { SummaryCard(selected, summary, state.transactionCount) }
            } else {
                item {
                    Text(
                        "Nu ai încă tranzacții. Importă un extras ca să începi.",
                        style = PungaType.body,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp)
                    )
                }
            }

            // Singurul buton accent din ecran
            item {
                Column {
                    Button(
                        onClick = { picker.launch(arrayOf("application/pdf")) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.secondary,
                            contentColor = colors.onSecondary
                        )
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Importă extras", style = PungaType.titleMd)
                    }
                    ImportStatus(importState.isLoading, importState.aiRunning, importState.errorMessage, importState.lastImport)
                }
            }

            if (summary != null && selected != null && summary.byCategory.isNotEmpty()) {
                item { DonutCard(summary) }
                item { CategoriesCard(summary) }
            }

            item { TrustNote() }

            if (selected != null) {
                item {
                    TextButton(onClick = { confirmDelete = true }) {
                        Text("Șterge luna", color = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }

    // Lista lunilor importate (apăsare pe numele lunii)
    if (showMonthList) {
        AlertDialog(
            onDismissRequest = { showMonthList = false },
            title = { Text("Alege luna") },
            text = {
                LazyColumn {
                    items(state.months) { month ->
                        TextButton(
                            onClick = { summaryViewModel.selectMonth(month); showMonthList = false },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(month.label(), style = PungaType.body) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMonthList = false }) { Text("Închide") } }
        )
    }

    if (confirmDelete && selected != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Ștergi ${selected.label()}?") },
            text = { Text("Se șterg toate tranzacțiile din această lună, inclusiv corecțiile tale de categorie. Poți reimporta extrasul oricând.") },
            confirmButton = {
                TextButton(onClick = { summaryViewModel.deleteMonth(selected); confirmDelete = false }) { Text("Șterge") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Anulează") } }
        )
    }
}

@Composable
private fun MonthSelector(
    label: String,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onLabelClick: () -> Unit
) {
    val buttonColors = IconButtonDefaults.iconButtonColors(
        contentColor = MaterialTheme.colorScheme.onSurface,
        disabledContentColor = LocalPunga.current.inkFaint
    )
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onBack, enabled = canGoBack, colors = buttonColors) {
            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Luna anterioară")
        }
        Text(
            label,
            style = PungaType.titleLg,
            modifier = Modifier.clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Button, onClick = onLabelClick)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        )
        IconButton(onClick = onForward, enabled = canGoForward, colors = buttonColors) {
            Icon(Icons.Rounded.ChevronRight, contentDescription = "Luna următoare")
        }
    }
}

@Composable
private fun SummaryCard(month: YearMonth, summary: SpendingSummary, transactionCount: Int) {
    val colors = MaterialTheme.colorScheme
    val net = summary.income - summary.expenses
    val positive = net.minorUnits >= 0

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("Cheltuieli în ${month.monthName()}", style = PungaType.bodySm, color = colors.onSurfaceVariant)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(summary.expenses.format(), style = PungaType.amountDisplay)
                Spacer(Modifier.width(6.dp))
                Text(
                    "lei", style = PungaType.amountMd, color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
            HorizontalDivider(Modifier.padding(vertical = 16.dp), color = colors.outlineVariant)
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("Venituri", style = PungaType.bodySm, color = colors.onSurfaceVariant)
                    Text("${summary.income.format()} lei", style = PungaType.amountMd)
                }
                Column(Modifier.weight(1f)) {
                    Text("Sold net", style = PungaType.bodySm, color = colors.onSurfaceVariant)
                    Text(
                        "${net.formatSigned()} lei", style = PungaType.amountMd,
                        color = if (positive) colors.tertiary else colors.error
                    )
                }
            }
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Description, contentDescription = null,
                    modifier = Modifier.size(18.dp), tint = colors.onSurfaceVariant
                )
                Spacer(Modifier.width(8.dp))
                Text("$transactionCount tranzacții · extras BRD", style = PungaType.bodySm, color = colors.onSurfaceVariant)
            }
        }
    }
}

// Mesajele importului, simplu, până facem ecranele de import din design.
@Composable
private fun ImportStatus(
    isLoading: Boolean,
    aiRunning: Boolean,
    error: String?,
    result: com.danieltifui.punga.ui.importing.ImportResult?
) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (isLoading || aiRunning) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (aiRunning) Text("Categorizez cu AI… poate dura jumătate de minut.", style = PungaType.bodySm, color = colors.onSurfaceVariant)
        error?.let { Text(it, style = PungaType.bodySm, color = colors.error) }
        result?.let { r ->
            Text("Importate ${r.newCount} tranzacții noi din ${r.totalCount}.", style = PungaType.bodySm)
            Text(
                if (r.totalsMatch) "Totalul se potrivește cu extrasul" else "Atenție: totalul nu se potrivește cu extrasul",
                style = PungaType.bodySm,
                color = if (r.totalsMatch) colors.tertiary else colors.error
            )
            r.aiCategorized?.let { n ->
                if (n > 0) Text("AI a categorizat $n comercianți noi. Verifică-i în Tranzacții.", style = PungaType.bodySm)
            }
        }
    }
}

private data class Slice(val name: String, val percent: Double, val color: Color)

// Maxim 11 felii: primele 10 categorii + "Altele (N)".
@Composable
private fun buildSlices(list: List<CategoryTotal>): List<Slice> {
    val top = list.take(10).map { Slice(it.category, it.percent, categoryColor(it.category)) }
    if (list.size <= 10) return top
    val rest = list.drop(10)
    return top + Slice("Altele (${rest.size})", rest.sumOf { it.percent }, LocalPunga.current.catOther)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DonutCard(summary: SpendingSummary) {
    val colors = MaterialTheme.colorScheme
    val slices = buildSlices(summary.byCategory)
    val track = colors.surfaceContainerHighest
    val description = "Cheltuieli pe categorii: " +
            slices.joinToString(", ") { "${it.name} ${percentText(it.percent)}" }

    PungaCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Pe categorii", style = PungaType.titleMd)
            Text("${summary.byCategory.size} categorii", style = PungaType.caption, color = colors.onSurfaceVariant)
        }

        Box(
            Modifier.padding(vertical = 16.dp).size(196.dp).align(Alignment.CenterHorizontally)
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 22.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                val topLeft = Offset(inset, inset)

                drawArc(
                    color = track, startAngle = 0f, sweepAngle = 360f, useCenter = false,
                    topLeft = topLeft, size = arcSize, style = Stroke(width = stroke)
                )
                // Începe la ora 12, în sensul acelor de ceas, descrescător
                var start = -90f
                slices.forEach { slice ->
                    val sweep = (slice.percent / 100.0 * 360.0).toFloat()
                    val visible = (sweep - 1.8f).coerceAtLeast(0.6f)   // gol de ~0,5% între felii
                    drawArc(
                        color = slice.color, startAngle = start, sweepAngle = visible, useCenter = false,
                        topLeft = topLeft, size = arcSize, style = Stroke(width = stroke)
                    )
                    start += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Total", style = PungaType.caption, color = colors.onSurfaceVariant)
                Text(summary.expenses.format(), style = PungaType.amountMd)
                Text("lei", style = PungaType.caption, color = colors.onSurfaceVariant)
            }
        }

        // Legenda cu text, ca să nu depindă doar de culoare
        FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            slices.forEach { slice ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(slice.color, CircleShape))
                    Spacer(Modifier.width(6.dp))
                    Text(slice.name, style = PungaType.caption, color = colors.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun CategoriesCard(summary: SpendingSummary) {
    val maxMinor = summary.byCategory.maxOfOrNull { it.total.minorUnits } ?: 0L
    PungaCard {
        Text("Unde s-au dus banii", style = PungaType.titleMd)
        Spacer(Modifier.height(4.dp))
        summary.byCategory.forEach { CategoryRow(it, maxMinor) }
    }
}

@Composable
private fun CategoryRow(item: CategoryTotal, maxMinor: Long) {
    val colors = MaterialTheme.colorScheme
    val color = categoryColor(item.category)
    // Bara e relativă la cea mai mare categorie; procentul afișat e din total
    val fraction = if (maxMinor == 0L) 0f else (item.total.minorUnits.toFloat() / maxMinor).coerceIn(0f, 1f)

    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.size(40.dp).background(color.copy(alpha = 0.14f), MaterialTheme.shapes.medium),
            contentAlignment = Alignment.Center
        ) {
            Icon(categoryIcon(item.category), contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Text(item.category, style = PungaType.body, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(item.total.format(), style = PungaType.amountMd)
                    Text(percentText(item.percent), style = PungaType.caption, color = colors.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier.fillMaxWidth().height(6.dp)
                    .clip(RoundedCornerShape(99.dp)).background(colors.surfaceContainerHighest)
            ) {
                Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(color, RoundedCornerShape(99.dp)))
            }
        }
    }
}

// Mesajul de încredere: discret, o dată pe ecran, la final.
@Composable
private fun TrustNote() {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.Lock, contentDescription = null,
            modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(6.dp))
        Text("Toate datele rămân pe telefonul tău", style = PungaType.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PungaCard(content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}