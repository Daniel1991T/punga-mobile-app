package com.danieltifui.punga.ui.home

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.danieltifui.punga.domain.model.CategorySource   // verifică pachetul exact
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.summary.CategoryTotal
import com.danieltifui.punga.domain.summary.SpendingSummary
import com.danieltifui.punga.domain.summary.TRANSFERS_CATEGORY
import com.danieltifui.punga.domain.summary.spendingMinor
import com.danieltifui.punga.domain.summary.transferMinor
import com.danieltifui.punga.ui.components.bleed
import com.danieltifui.punga.ui.components.categoryIcon
import com.danieltifui.punga.ui.format.formatSigned
import com.danieltifui.punga.ui.format.percentText
import com.danieltifui.punga.ui.subscriptions.SubscriptionsUiState
import com.danieltifui.punga.ui.subscriptions.SubscriptionsViewModel
import com.danieltifui.punga.ui.summary.SummaryViewModel
import com.danieltifui.punga.ui.theme.LocalPunga
import com.danieltifui.punga.ui.theme.Manrope
import com.danieltifui.punga.ui.theme.PungaType
import com.danieltifui.punga.ui.theme.categoryColor
import com.danieltifui.punga.ui.theme.onCatColor
import kotlinx.coroutines.delay
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

private val ro: Locale = Locale.forLanguageTag("ro-RO")

private fun YearMonth.label(): String =
    format(DateTimeFormatter.ofPattern("LLLL yyyy", ro)).replaceFirstChar { it.uppercase() }

private fun YearMonth.monthName(): String =
    format(DateTimeFormatter.ofPattern("LLLL", ro))

@Composable
fun HomeScreen(
    onOpenTransactions: (String?) -> Unit,
    modifier: Modifier = Modifier,
    summaryViewModel: SummaryViewModel = hiltViewModel(),
    onOpenImport: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenSubscriptions: () -> Unit,
    subscriptionsViewModel: SubscriptionsViewModel = hiltViewModel(),
) {
    val state by summaryViewModel.state.collectAsStateWithLifecycle()
    val subscriptions by subscriptionsViewModel.state.collectAsStateWithLifecycle()

    var confirmDelete by remember { mutableStateOf(false) }
    var showMonthList by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    val summary = state.summary
    val selected = state.selected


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
            IconButton(onClick = { onOpenTransactions(null) }) {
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
                Button(
                    onClick = onOpenImport,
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
            }

            if (summary != null && selected != null) {
                if (summary.byCategory.isNotEmpty()) item { DonutCard(summary) }
                if (summary.byCategory.isNotEmpty() || summary.transfers.minorUnits > 0) {
                    item {
                        CategoriesCard(
                            summary, state.monthTransactions,
                            onSeeAll = onOpenTransactions, onOpenRules = onOpenRules
                        )
                    }
                }
            }

            if (subscriptions.items.isNotEmpty()) {
                item { SubscriptionsEntry(subscriptions, onOpenSubscriptions) }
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
    // Sold net real: includem și transferurile trimise, ca să se potrivească cu extrasul
    val net = summary.income - summary.expenses - summary.transfers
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
            if (summary.transfers.minorUnits > 0) {
                Text(
                    "Transferuri trimise: ${summary.transfers.format()} lei · nu intră în cheltuieli",
                    style = PungaType.bodySm,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp)
                )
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

private data class Slice(val name: String, val percent: Double, val color: Color)

// Maxim 11 felii: primele 10 categorii + "Altele (N)".
@Composable
private fun buildSlices(all: List<CategoryTotal>): List<Slice> {
    // Categoriile în care retururile depășesc plățile nu au felie
    val list = all.filter { it.percent > 0.0 }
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

private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
private val StandardEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

@Composable
private fun CategoriesCard(
    summary: SpendingSummary,
    transactions: List<Transaction>,
    onSeeAll: (String) -> Unit,
    onOpenRules: () -> Unit
) {
    val maxMinor = summary.byCategory.maxOfOrNull { it.total.minorUnits } ?: 0L
    // O singură categorie deschisă odată
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }

    // „Elimină animațiile” din setările telefonului: fără tranziție
    val context = LocalContext.current
    val animate = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }

    PungaCard(contentPadding = PaddingValues(horizontal = 8.dp, vertical = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Unde s-au dus banii", style = PungaType.titleMd)
            FilledTonalButton(
                onClick = onOpenRules,
                modifier = Modifier.height(36.dp),
                contentPadding = PaddingValues(start = 12.dp, end = 8.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reguli", style = PungaType.label)
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
        summary.byCategory.forEach { item ->
            val inCategory = transactions
                .filter { it.isSpendingIn(item.category) }
                .sortedByDescending { it.date }
            CategoryBlock(
                item = item,
                maxMinor = maxMinor,
                transactions = inCategory,
                open = expanded == item.category,
                animate = animate,
                onToggle = { expanded = if (expanded == item.category) null else item.category },
                onSeeAll = { onSeeAll(item.category) }
            )
        }

        // Transferurile trimise: vizibile, dar în afara totalului de cheltuieli
        if (summary.transfers.minorUnits > 0) {
            val transferTx = transactions.filter { it.transferMinor() != 0L }.sortedByDescending { it.date }
            HorizontalDivider(
                Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            CategoryBlock(
                item = CategoryTotal(TRANSFERS_CATEGORY, summary.transfers, transferTx.size, 0.0),
                maxMinor = maxMinor,
                transactions = transferTx,
                open = expanded == TRANSFERS_CATEGORY,
                animate = animate,
                excluded = true,
                onToggle = { expanded = if (expanded == TRANSFERS_CATEGORY) null else TRANSFERS_CATEGORY },
                onSeeAll = { onSeeAll(TRANSFERS_CATEGORY) }
            )
        }
    }
}

// Plată sau retur din categoria dată (necategorizatele intră la „Altele”)
private fun Transaction.isSpendingIn(category: String): Boolean =
    spendingMinor() != 0L && (this.category ?: "Altele") == category

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CategoryBlock(
    item: CategoryTotal,
    maxMinor: Long,
    transactions: List<Transaction>,
    open: Boolean,
    animate: Boolean,
    excluded: Boolean = false,
    onToggle: () -> Unit,
    onSeeAll: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val color = if (excluded) colors.outline else categoryColor(item.category)
    val onCat = onCatColor()
    val fraction = if (maxMinor == 0L) 0f else (item.total.minorUnits.toFloat() / maxMinor).coerceIn(0f, 1f)

    // Fundal, avatar și pistă: 400 ms, curba standard
    val colorSpec = tween<Color>(if (animate) 400 else 0, easing = StandardEasing)
    val container by animateColorAsState(
        if (open) colors.surfaceContainerHighest else colors.surfaceContainerHighest.copy(alpha = 0f),
        colorSpec, label = "container"
    )
    val avatarBg by animateColorAsState(if (open) color else color.copy(alpha = 0.14f), colorSpec, label = "avatar")
    val iconTint by animateColorAsState(if (open) onCat else color, colorSpec, label = "icon")
    val track by animateColorAsState(
        if (open) colors.surfaceContainerLowest else colors.surfaceContainerHighest, colorSpec, label = "track"
    )

    // Dacă lista nouă iese din ecran, o aducem în vedere după deschidere
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(open) {
        if (open) {
            delay((if (animate) 450L else 0L).milliseconds)
            requester.bringIntoView()
        }
    }

    val count = transactions.size
    // Retururile au depășit plățile din categorie în această lună
    val refundsOnly = item.total.minorUnits < 0
    val description = when {
        excluded -> "${item.category}, ${item.total.format()} lei, nu intră în cheltuieli, $count tranzacții"
        refundsOnly -> "${item.category}, ${item.total.format()} lei, mai mult returnat decât plătit, $count tranzacții"
        else -> "${item.category}, ${item.total.format()} lei, ${percentText(item.percent)} din cheltuieli, $count tranzacții"
    }

    Column(
        Modifier.fillMaxWidth()
            .bringIntoViewRequester(requester)
            .background(container, MaterialTheme.shapes.medium)
            .padding(horizontal = 8.dp)
    ) {
        // Rândul categoriei (zona de apăsare iese până la marginea containerului)
        Row(
            Modifier.bleed(16.dp)
                .clip(MaterialTheme.shapes.medium)
                .clickable(role = Role.Button, onClickLabel = if (open) "Restrânge" else "Extinde", onClick = onToggle)
                .semantics(mergeDescendants = true) {
                    contentDescription = description
                    stateDescription = if (open) "extins" else "restrâns"
                }
                .heightIn(min = 72.dp)
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier.size(40.dp).background(avatarBg, MaterialTheme.shapes.medium),
                contentAlignment = Alignment.Center
            ) {
                Icon(categoryIcon(item.category), contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Text(
                        item.category,
                        style = PungaType.body.copy(fontWeight = if (open) FontWeight.Bold else null),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(item.total.format(), style = PungaType.amountMd)
                        Text(
                            when {
                                excluded -> "nu intră în total"
                                refundsOnly -> "retururi"
                                else -> percentText(item.percent)
                            },
                            style = PungaType.caption,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)).background(track)) {
                    Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(color, RoundedCornerShape(99.dp)))
                }
            }
        }

        AnimatedVisibility(
            visible = open,
            enter = expandVertically(tween(if (animate) 400 else 0, easing = EmphasizedDecelerate)) +
                    fadeIn(tween(if (animate) 300 else 0, delayMillis = if (animate) 50 else 0)),
            exit = shrinkVertically(tween(if (animate) 350 else 0, easing = EmphasizedAccelerate)) +
                    fadeOut(tween(if (animate) 200 else 0, easing = EmphasizedAccelerate))
        ) {
            // Până la 6 tranzacții: toate. Peste 6: primele 5 + „Vezi toate”
            val tooMany = transactions.size > 6
            val shown = if (tooMany) transactions.take(5) else transactions
            Column(Modifier.padding(bottom = 8.dp)) {
                shown.forEachIndexed { index, tx ->
                    if (index > 0) HorizontalDivider(color = colors.outlineVariant)
                    TransactionLine(tx)
                }
                if (tooMany) {
                    HorizontalDivider(color = colors.outlineVariant)
                    Box(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .clip(MaterialTheme.shapes.small)
                            .clickable(role = Role.Button, onClick = { onSeeAll(item.category) }),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            "Vezi toate cele ${transactions.size} tranzacții",
                            style = PungaType.bodySm.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                            color = colors.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionLine(tx: Transaction) {
    val colors = MaterialTheme.colorScheme
    val isAi = tx.categorySource == CategorySource.AI
    val spoken = tx.date.format(DateTimeFormatter.ofPattern("d MMMM", ro)) + ", ${tx.merchant}, ${tx.amount.format()} lei" +
            if (isAi) ", categorisită de AI, de verificat" else ""

    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) { contentDescription = spoken },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            tx.date.format(DateTimeFormatter.ofPattern("d MMM", ro)),
            style = PungaType.bodySm,
            color = colors.onSurfaceVariant,
            modifier = Modifier.width(48.dp)
        )
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(tx.merchant, style = PungaType.body, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            if (isAi) {
                Spacer(Modifier.width(8.dp))
                Text(
                    "AI",
                    style = PungaType.caption.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSecondaryContainer,
                    modifier = Modifier
                        .background(colors.secondaryContainer, MaterialTheme.shapes.extraSmall)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        Text(tx.amount.format(), style = PungaType.amountRow)
    }
}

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
private fun PungaCard(
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column(Modifier.padding(contentPadding), content = content)
    }
}

@Composable
private fun SubscriptionsEntry(state: SubscriptionsUiState, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val count = state.items.size
    val flagged = state.items.count { it.higherThanUsual }
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier.size(40.dp).background(colors.surfaceContainerHighest, MaterialTheme.shapes.medium),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.Autorenew, null, tint = colors.primary, modifier = Modifier.size(22.dp)) }
            Column(Modifier.weight(1f)) {
                Text("Abonamente detectate", style = PungaType.body.copy(fontWeight = FontWeight.Bold))
                Text(
                    (if (count == 1) "o plată recurentă" else "$count plăți recurente") +
                            " · ${state.monthlyTotal.format()} lei pe lună" +
                            if (flagged > 0) " · $flagged de verificat" else "",
                    style = PungaType.bodySm, color = colors.onSurfaceVariant
                )
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = colors.onSurfaceVariant)
        }
    }
}