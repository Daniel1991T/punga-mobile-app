package com.danieltifui.punga.ui.transactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.danieltifui.punga.domain.model.CategorySource   // verifică pachetul
import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType
import com.danieltifui.punga.domain.model.isCredit
import com.danieltifui.punga.ui.components.AiBadge
import com.danieltifui.punga.ui.components.CategoryTag
import com.danieltifui.punga.ui.components.bleed
import com.danieltifui.punga.ui.components.categoryIcon
import com.danieltifui.punga.ui.format.formatSigned
import com.danieltifui.punga.ui.format.transactionsText
import com.danieltifui.punga.ui.summary.SummaryViewModel
import com.danieltifui.punga.ui.theme.PungaType
import com.danieltifui.punga.ui.theme.categoryColor
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ro: Locale = Locale.forLanguageTag("ro-RO")

private enum class TypeFilter { ALL, EXPENSES, INCOME }

private fun normalize(s: String) = s.trim().lowercase()

private fun LocalDate.dayLabel(): String =
    format(DateTimeFormatter.ofPattern("EEEE, d MMMM", ro)).replaceFirstChar { it.uppercase() }

private fun YearMonth.label(): String =
    format(DateTimeFormatter.ofPattern("LLLL yyyy", ro)).replaceFirstChar { it.uppercase() }

@Composable
fun TransactionsScreen(
    modifier: Modifier = Modifier,
    initialCategory: String? = null,
    onInitialCategoryConsumed: () -> Unit = {},
    summaryViewModel: SummaryViewModel = hiltViewModel(),
    viewModel: TransactionsViewModel = hiltViewModel(),
    initialReviewOnly: Boolean = false,
    onInitialReviewConsumed: () -> Unit = {},
) {
    val summaryState by summaryViewModel.state.collectAsStateWithLifecycle()
    val all by viewModel.all.collectAsStateWithLifecycle()
    val suggestion by viewModel.suggestion.collectAsStateWithLifecycle()
    val tagNames by viewModel.tagNames.collectAsStateWithLifecycle()
    val monthTx = summaryState.monthTransactions
    val colors = MaterialTheme.colorScheme

    var query by rememberSaveable { mutableStateOf("") }
    var typeFilter by rememberSaveable { mutableStateOf(TypeFilter.ALL) }
    var aiOnly by rememberSaveable { mutableStateOf(initialReviewOnly) }
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showMonths by remember { mutableStateOf(false) }
    var category by rememberSaveable { mutableStateOf(initialCategory) }

    // Venim din „Vezi toate”: filtrul pe categorie e deja pus, restul se curăță
    LaunchedEffect(initialCategory) {
        if (initialCategory != null) {
            category = initialCategory
            typeFilter = TypeFilter.ALL
            aiOnly = false
            query = ""
            onInitialCategoryConsumed()
        }
    }

    LaunchedEffect(initialReviewOnly) {
        if (initialReviewOnly) {
            aiOnly = true
            typeFilter = TypeFilter.ALL
            category = null
            query = ""
            onInitialReviewConsumed()
        }
    }

    fun categoryOf(tx: Transaction) = tx.category ?: if (tx.type == TransactionType.INCOME) "Venit" else "Altele"

    val categoriesInMonth = remember(monthTx) {
        monthTx.filter { it.type != TransactionType.INCOME }   // plăți și retururi
            .groupingBy { categoryOf(it) }.eachCount()
            .entries.sortedByDescending { it.value }.map { it.key }
    }
    val activeCategory = category?.takeIf { it in categoriesInMonth }
    val reviewCount = monthTx.count { it.categorySource == CategorySource.AI }

    val groups = remember(monthTx, query, typeFilter, activeCategory, aiOnly) {
        val q = query.trim()
        monthTx.filter { tx ->
            (typeFilter == TypeFilter.ALL ||
                    (typeFilter == TypeFilter.EXPENSES && tx.type != TransactionType.INCOME) ||
                    (typeFilter == TypeFilter.INCOME && tx.type == TransactionType.INCOME)) &&
                    (activeCategory == null || categoryOf(tx) == activeCategory) &&
                    (!aiOnly || tx.categorySource == CategorySource.AI) &&
                    (q.isEmpty() || tx.merchant.contains(q, ignoreCase = true) || tx.amount.format().contains(q) ||
                            tx.note?.contains(q, ignoreCase = true) == true ||
                            tx.tags.any { it.contains(q, ignoreCase = true) })
        }
            .sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.id })
            .groupBy { it.date }
            .toList()
    }
    val noFilters = typeFilter == TypeFilter.ALL && activeCategory == null && !aiOnly

    Column(modifier.fillMaxSize()) {

        // Bara de sus: titlu + lună și număr de tranzacții, selectorul lunii la dreapta
        Row(
            Modifier.fillMaxWidth().height(64.dp).padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Tranzacții", style = PungaType.titleLg)
                summaryState.selected?.let {
                    Text(
                        "${it.label()} · ${transactionsText(monthTx.size)}",
                        style = PungaType.bodySm, color = colors.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = { showMonths = true }) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = "Alege luna")
            }
        }

        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            item { SearchField(query) { query = it } }

            item {
                Row(
                    Modifier.padding(top = 12.dp)
                        .bleed(16.dp)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PungaFilterChip(selected = noFilters, onClick = {
                        typeFilter = TypeFilter.ALL; category = null; aiOnly = false
                    }) { Text("Toate", style = PungaType.label) }

                    PungaFilterChip(selected = typeFilter == TypeFilter.EXPENSES, onClick = {
                        typeFilter = if (typeFilter == TypeFilter.EXPENSES) TypeFilter.ALL else TypeFilter.EXPENSES
                    }) { Text("Cheltuieli", style = PungaType.label) }

                    PungaFilterChip(selected = typeFilter == TypeFilter.INCOME, onClick = {
                        typeFilter = if (typeFilter == TypeFilter.INCOME) TypeFilter.ALL else TypeFilter.INCOME
                    }) { Text("Venituri", style = PungaType.label) }

                    // Filtru pe categorie: meniu cu categoriile lunii
                    var menuOpen by remember { mutableStateOf(false) }
                    Box {
                        PungaFilterChip(
                            selected = activeCategory != null,
                            onClick = { menuOpen = true },
                            leading = { Icon(Icons.Rounded.Category, null, Modifier.size(18.dp)) },
                            trailing = { Icon(Icons.Rounded.ArrowDropDown, null, Modifier.size(18.dp)) }
                        ) { Text(activeCategory ?: "Categorie", style = PungaType.label) }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Toate categoriile") },
                                onClick = { category = null; menuOpen = false }
                            )
                            categoriesInMonth.forEach { name ->
                                DropdownMenuItem(
                                    text = { Text(name) },
                                    onClick = { category = name; menuOpen = false }
                                )
                            }
                        }
                    }

                    PungaFilterChip(selected = aiOnly, onClick = { aiOnly = !aiOnly }) {
                        AiBadge()
                        Spacer(Modifier.width(6.dp))
                        Text("De verificat · $reviewCount", style = PungaType.label)
                    }
                }
            }

            if (groups.isEmpty()) {
                item {
                    Text(
                        if (monthTx.isEmpty()) "Nu ai încă tranzacții. Importă un extras din Acasă."
                        else "Nicio tranzacție nu se potrivește filtrelor.",
                        style = PungaType.body, color = colors.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp)
                    )
                }
            }

            groups.forEach { (date, list) ->
                item(key = date.toEpochDay()) {
                    DayHeader(date, list)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
                        border = BorderStroke(1.dp, colors.outlineVariant)
                    ) {
                        Column {
                            list.forEachIndexed { index, tx ->
                                if (index > 0) HorizontalDivider(Modifier.padding(start = 68.dp), color = colors.outlineVariant)
                                TransactionRow(tx) { openId = tx.id }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    // Detaliul / corectarea unei tranzacții
    val openTx = monthTx.firstOrNull { it.id == openId }
    if (openTx != null) {
        val sameMerchantCount = all.count {
            normalize(it.merchant) == normalize(openTx.merchant) &&
                    (it.categorySource != CategorySource.USER || it.id == openTx.id)
        }
        TransactionSheet(
            tx = openTx,
            suggested = categoriesInMonth,
            sameMerchantCount = sameMerchantCount,
            allTags = tagNames,
            onDismiss = { openId = null },
            onConfirm = { chosen, applyToAll, note, tags ->
                viewModel.save(openTx, chosen, applyToAll, note, tags)
                openId = null
            }
        )
    }

    // Învățare din corecturi: a doua mutare a aceluiași comerciant propune o regulă
    suggestion?.let { s ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissSuggestion(forever = false) },
            title = { Text("Creez o regulă?") },
            text = {
                Text(
                    "Ai mutat de ${s.corrections} ori „${s.keyword}” la ${s.category}. " +
                            "Cu o regulă, plățile viitoare de la acest comerciant ajung singure acolo" +
                            when (s.affected) {
                                0 -> "."
                                1 -> ", iar o tranzacție existentă se corectează acum."
                                else -> ", iar ${transactionsText(s.affected)} existente se corectează acum."
                            }
                )
            },
            confirmButton = { TextButton(onClick = viewModel::acceptSuggestion) { Text("Creează regula") } },
            dismissButton = { TextButton(onClick = { viewModel.dismissSuggestion(forever = true) }) { Text("Nu, mulțumesc") } }
        )
    }

    if (showMonths) {
        AlertDialog(
            onDismissRequest = { showMonths = false },
            title = { Text("Alege luna") },
            text = {
                LazyColumn {
                    items(summaryState.months) { month ->
                        TextButton(
                            onClick = { summaryViewModel.selectMonth(month); showMonths = false },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(month.label(), style = PungaType.body) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMonths = false }) { Text("Închide") } }
        )
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(50),
        color = colors.surfaceContainerLowest,
        border = BorderStroke(1.dp, colors.outline),
        modifier = Modifier.fillMaxWidth().height(48.dp)
    ) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = PungaType.body.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text("Caută comerciant sau sumă", style = PungaType.body, color = colors.onSurfaceVariant)
                        }
                        inner()
                    }
                }
            )
            if (value.isNotEmpty()) {
                IconButton(onClick = { onChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Șterge căutarea")
                }
            }
        }
    }
}

@Composable
private fun PungaFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    label: @Composable RowScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Row(verticalAlignment = Alignment.CenterVertically, content = label) },
        leadingIcon = if (selected) ({ Icon(Icons.Rounded.Check, null, Modifier.size(18.dp)) }) else leading,
        trailingIcon = trailing,
        shape = MaterialTheme.shapes.small,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Color.Transparent,
            labelColor = colors.onSurface,
            iconColor = colors.onSurfaceVariant,
            selectedContainerColor = colors.primaryContainer,
            selectedLabelColor = colors.onPrimaryContainer,
            selectedLeadingIconColor = colors.onPrimaryContainer,
            selectedTrailingIconColor = colors.onPrimaryContainer
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true, selected = selected,
            borderColor = colors.outline, selectedBorderColor = Color.Transparent
        )
    )
}

// Antetul zilei: data la stânga, totalul zilei la dreapta
@Composable
private fun DayHeader(date: LocalDate, list: List<Transaction>) {
    val colors = MaterialTheme.colorScheme
    val credits = list.filter { it.type.isCredit }.sumOf { it.amount.minorUnits }
    val expenses = list.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount.minorUnits }
    val net = Money(credits - expenses, list.first().amount.currency)
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 20.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(date.dayLabel(), style = PungaType.label, color = colors.onSurfaceVariant)
        Text(
            "${net.formatSigned()} lei",
            style = PungaType.label,
            color = if (net.minorUnits > 0) colors.tertiary else colors.onSurfaceVariant
        )
    }
}

// Rând de tranzacție, 72dp: avatar, comerciant, etichetă (+AI), sumă
@Composable
private fun TransactionRow(tx: Transaction, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val income = tx.type == TransactionType.INCOME
    val credit = tx.type.isCredit                       // încasare sau retur: suma cu „+”
    val category = tx.category ?: if (income) "Venit" else "Altele"
    val label = if (tx.type == TransactionType.REFUND) "$category · retur" else category
    val accent = if (income) colors.tertiary else categoryColor(category)
    val isAi = tx.categorySource == CategorySource.AI
    val amountText = if (credit) "+${tx.amount.format()}" else "\u2212${tx.amount.format()}"

    // Starea „apăsat": fundal surface-sunken
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    Row(
        Modifier.fillMaxWidth()
            .background(if (pressed) colors.surfaceContainerHighest else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = "${tx.merchant}, $label, $amountText lei" +
                        (if (isAi) ", categorisită de AI, de verificat" else "") +
                        (tx.note?.let { ", notă: $it" } ?: "") +
                        (if (tx.tags.isNotEmpty()) ", etichete: ${tx.tags.joinToString()}" else "")
            }
            .heightIn(min = 72.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.size(40.dp).background(colors.surfaceContainerHighest, MaterialTheme.shapes.medium),
            contentAlignment = Alignment.Center
        ) {
            Icon(categoryIcon(category), contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(tx.merchant, style = PungaType.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryTag(label, accent, Modifier.weight(1f, fill = false))
                if (isAi) {
                    Spacer(Modifier.width(6.dp))
                    AiBadge()
                }
            }
            // Nota ta, pe un rând, sub etichetă
            // Etichetele (cu #) și nota ta, pe un rând, sub etichetă: „#Vacanță Grecia · caiet mate”
            val extra = (tx.tags.map { "#$it" } + listOfNotNull(tx.note)).joinToString(" · ")
            if (extra.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(extra, style = PungaType.bodySm, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(amountText, style = PungaType.amountRow, color = if (credit) colors.tertiary else colors.onSurface)
            Text("lei", style = PungaType.caption, color = colors.onSurfaceVariant)
        }
    }
}