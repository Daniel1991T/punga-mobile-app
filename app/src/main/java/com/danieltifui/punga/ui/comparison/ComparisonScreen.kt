package com.danieltifui.punga.ui.comparison

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.summary.CategoryChange
import com.danieltifui.punga.domain.summary.MonthComparison
import com.danieltifui.punga.domain.summary.MonthTotal
import com.danieltifui.punga.ui.components.categoryIcon
import com.danieltifui.punga.ui.format.percentText
import com.danieltifui.punga.ui.summary.SummaryViewModel
import com.danieltifui.punga.ui.theme.LocalPunga
import com.danieltifui.punga.ui.theme.PungaType
import com.danieltifui.punga.ui.theme.categoryColor
import com.danieltifui.punga.ui.transactions.TransactionsViewModel
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val ro: Locale = Locale.forLanguageTag("ro-RO")

private fun YearMonth.fullName(): String = format(DateTimeFormatter.ofPattern("LLLL", ro))
private fun YearMonth.shortLabel(): String =
    format(DateTimeFormatter.ofPattern("MMM", ro)).removeSuffix(".").replaceFirstChar { it.uppercase() }

private fun lei(minor: Long): String = Money(minor, "RON").format()
private fun thousands(minor: Long): String = String.format(ro, "%,d", minor / 100)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComparisonScreen(
    modifier: Modifier = Modifier,
    transactionsViewModel: TransactionsViewModel = hiltViewModel()
) {
    val colors = MaterialTheme.colorScheme
    val all by transactionsViewModel.all.collectAsStateWithLifecycle()
    var range by rememberSaveable { mutableIntStateOf(6) }

    // Fereastra graficului e ancorată la cea mai nouă lună cu date și nu se mută niciodată
    val latest = remember(all) { all.maxOfOrNull { YearMonth.from(it.date) } }
    var pickedKey by rememberSaveable { mutableStateOf<String?>(null) }
    val picked = pickedKey?.let { runCatching { YearMonth.parse(it) }.getOrNull() }

    Column(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 16.dp), verticalArrangement = Arrangement.Center) {
            Text("Comparație", style = PungaType.titleLg)
            Text(
                if (range == 6) "Ultimele 6 luni" else "Ultimele 12 luni",
                style = PungaType.bodySm, color = colors.onSurfaceVariant
            )
        }

        if (latest == null) {
            Text(
                "Nu ai încă tranzacții. Importă un extras din Acasă.",
                style = PungaType.body, color = colors.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
            return@Column
        }

        val totals = remember(all, latest, range) { MonthComparison.monthlyTotals(all, latest, range) }
        // Luna aleasă; dacă iese din fereastră (după schimbarea 12 → 6 luni), revenim la ultima
        val shown = if (picked != null && totals.any { it.month == picked && it.hasData }) picked else latest
        val current = totals.first { it.month == shown }
        // Luna dinainte, chiar dacă e în afara ferestrei
        val previous = MonthComparison.monthlyTotals(all, shown, 2).first()
        val percent = if (previous.hasData) MonthComparison.percentChange(current.expensesMinor, previous.expensesMinor) else null
        val changes = remember(all, shown) { MonthComparison.categoryChanges(all, shown) }
        val withData = totals.filter { it.hasData }
        val average = if (withData.isEmpty()) 0L else withData.sumOf { it.expensesMinor } / withData.size

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val options = listOf(6 to "6 luni", 12 to "12 luni")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                options.forEachIndexed { index, (value, label) ->
                    SegmentedButton(
                        selected = range == value,
                        onClick = { range = value },
                        shape = SegmentedButtonDefaults.itemShape(index, options.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = colors.primaryContainer,
                            activeContentColor = colors.onPrimaryContainer
                        )
                    ) { Text(label, style = PungaType.label) }
                }
            }

            // ---------- Cardul cu graficul ----------
            ComparisonCard {
                val prevName = shown.minusMonths(1).fullName()
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${shown.fullName().replaceFirstChar { it.uppercase() }} față de $prevName",
                        style = PungaType.bodySm, color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (shown != latest) {
                        TextButton(onClick = { pickedKey = null }) { Text("Ultima lună") }
                    }
                }
                Row(
                    Modifier.padding(top = 2.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("${lei(current.expensesMinor)} lei", style = PungaType.amountLg)
                    if (percent != null) {
                        DeltaPill(
                            icon = when {
                                percent > 0 -> Icons.Rounded.ArrowUpward
                                percent < 0 -> Icons.Rounded.ArrowDownward
                                else -> Icons.Rounded.Remove
                            },
                            text = percentText(abs(percent)),
                            good = percent <= 0,
                            description = when {
                                percent > 0 -> "crește cu ${percentText(percent)}"
                                percent < 0 -> "scade cu ${percentText(abs(percent))}"
                                else -> "neschimbat"
                            },
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }
                if (percent == null) {
                    Text(
                        "Nu ai date pentru $prevName, deci nu pot compara.",
                        style = PungaType.caption, color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }
                MonthBars(totals, shown, average) { pickedKey = if (it == latest) null else it.toString() }
                Text(
                    "Media lunilor cu date: ${lei(average)} lei · apasă pe o bară ca să compari altă lună",
                    style = PungaType.caption, color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }

            // ---------- Cardul pe categorii ----------
            ComparisonCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Pe categorii", style = PungaType.titleMd)
                    Text("↑ crește · ↓ scade", style = PungaType.caption, color = colors.onSurfaceVariant)
                }
                val prevShort = shown.minusMonths(1).format(DateTimeFormatter.ofPattern("MMM", ro))
                changes.forEach { CategoryChangeRow(it, prevShort) }
            }
        }
    }
}

@Composable
private fun ComparisonCard(content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) { Column(Modifier.padding(16.dp), content = content) }
}

// Creșterea de cheltuieli e „warning" + ↑, scăderea „positive" + ↓: săgeata poartă sensul, nu doar culoarea
@Composable
private fun DeltaPill(icon: ImageVector, text: String, good: Boolean, description: String, modifier: Modifier = Modifier) {
    val tint = if (good) MaterialTheme.colorScheme.tertiary else LocalPunga.current.warning
    Row(
        modifier
            .background(tint.copy(alpha = 0.14f), RoundedCornerShape(99.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(16.dp), tint = tint)
        Spacer(Modifier.width(2.dp))
        Text(text, style = PungaType.label.copy(fontWeight = FontWeight.Bold), color = tint)
    }
}

@Composable
private fun MonthBars(totals: List<MonthTotal>, selected: YearMonth, average: Long, onSelect: (YearMonth) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val max = totals.maxOfOrNull { it.expensesMinor }?.coerceAtLeast(1L) ?: 1L
    val chartHeight = 150.dp
    val labelSpace = 20.dp            // loc pentru suma de deasupra barei alese
    val lineColor = colors.outline
    val description = "Cheltuieli pe luni: " + totals.joinToString(", ") {
        "${it.month.shortLabel()} ${if (it.hasData) lei(it.expensesMinor) + " lei" else "fără date"}"
    }

    Column(Modifier.semantics { contentDescription = description }) {
        Box(Modifier.fillMaxWidth().height(chartHeight)) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.Bottom) {
                totals.forEach { total ->
                    val on = total.month == selected
                    val barColor = when {
                        !total.hasData -> colors.outlineVariant
                        on -> colors.primary
                        else -> colors.primary.copy(alpha = 0.4f)
                    }
                    val barHeight = if (!total.hasData) 2.dp
                    else ((chartHeight - labelSpace) * (total.expensesMinor.toFloat() / max)).coerceAtLeast(4.dp)
                    Column(
                        Modifier.weight(1f).fillMaxHeight()
                            .clickable(enabled = total.hasData, onClickLabel = "Alege luna") { onSelect(total.month) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        if (on && total.hasData) {
                            Text(thousands(total.expensesMinor), style = PungaType.caption.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                        }
                        Box(
                            Modifier.fillMaxWidth(0.6f).height(barHeight)
                                .background(barColor, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        )
                    }
                }
            }
            // Linia punctată a mediei
            Canvas(Modifier.fillMaxSize()) {
                val usable = (chartHeight - labelSpace).toPx()
                val y = size.height - usable * (average.toFloat() / max)
                drawLine(
                    color = lineColor, start = Offset(0f, y), end = Offset(size.width, y),
                    strokeWidth = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            totals.forEach { total ->
                val on = total.month == selected
                Text(
                    total.month.shortLabel(),
                    style = PungaType.caption.copy(fontWeight = if (on) FontWeight.Bold else FontWeight.Normal),
                    color = if (on) colors.primary else colors.onSurfaceVariant,
                    textAlign = TextAlign.Center, maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CategoryChangeRow(change: CategoryChange, previousMonthLabel: String) {
    val colors = MaterialTheme.colorScheme
    val percent = MonthComparison.percentChange(change.currentMinor, change.previousMinor)

    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.size(40.dp).background(colors.surfaceContainerHighest, MaterialTheme.shapes.medium),
            contentAlignment = Alignment.Center
        ) {
            Icon(categoryIcon(change.category), null, tint = categoryColor(change.category), modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(change.category, style = PungaType.body.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${lei(change.currentMinor)} lei · $previousMonthLabel ${lei(change.previousMinor)}",
                style = PungaType.bodySm, color = colors.onSurfaceVariant
            )
        }
        if (percent == null) {
            DeltaPill(Icons.Rounded.AddCircle, "nou", good = false, description = "categorie nouă față de luna precedentă")
        } else {
            DeltaPill(
                icon = when {
                    percent > 0 -> Icons.Rounded.ArrowUpward
                    percent < 0 -> Icons.Rounded.ArrowDownward
                    else -> Icons.Rounded.Remove
                },
                text = percentText(abs(percent)),
                good = percent <= 0,
                description = when {
                    percent > 0 -> "crește cu ${percentText(percent)}"
                    percent < 0 -> "scade cu ${percentText(abs(percent))}"
                    else -> "neschimbat"
                }
            )
        }
    }
}