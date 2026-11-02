package com.danieltifui.punga.ui.rules

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.South
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.danieltifui.punga.domain.categorization.CategoryRule
import com.danieltifui.punga.domain.categorization.DefaultCategoryRules
import com.danieltifui.punga.domain.categorization.RuleSuggestion
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType
import com.danieltifui.punga.ui.components.categoryIcon
import com.danieltifui.punga.ui.format.rulesText
import com.danieltifui.punga.ui.format.transactionsText
import com.danieltifui.punga.ui.theme.PungaType
import com.danieltifui.punga.ui.theme.categoryColor

private sealed interface Route {
    data object Categories : Route
    data class Category(val name: String) : Route
    data class Editor(val category: String?) : Route
}

private data class RuleItem(val keyword: String, val isUser: Boolean)

@Composable
fun RulesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RulesViewModel = hiltViewModel()
) {
    val userRules by viewModel.userRules.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    var route by remember { mutableStateOf<Route>(Route.Categories) }

    val categories = remember(userRules) {
        (DefaultCategoryRules.categories + userRules.map { it.category }).distinct()
    }
    fun rulesFor(category: String): List<RuleItem> =
        userRules.filter { it.category == category }.map { RuleItem(it.keyword, true) } +
                DefaultCategoryRules.all.filter { it.category == category }.map { RuleItem(it.keyword, false) }

    // Înapoi pas cu pas: editor → categorie → listă → ieșire
    fun back() {
        when (val r = route) {
            Route.Categories -> onBack()
            is Route.Category -> route = Route.Categories
            is Route.Editor -> route = if (r.category != null) Route.Category(r.category) else Route.Categories
        }
    }
    BackHandler { back() }

    Column(modifier.fillMaxSize()) {
        when (val r = route) {
            Route.Categories -> CategoriesList(
                categories = categories,
                suggestions = suggestions,
                onAcceptSuggestion = viewModel::acceptSuggestion,
                onDismissSuggestion = viewModel::dismissSuggestion,
                ruleCount = { rulesFor(it).size },
                onBack = ::back,
                onOpen = { route = Route.Category(it) },
                onAdd = { route = Route.Editor(null) }
            )
            is Route.Category -> CategoryRules(
                category = r.name,
                rules = rulesFor(r.name),
                onBack = ::back,
                onAdd = { route = Route.Editor(r.name) },
                onDelete = viewModel::deleteRule
            )
            is Route.Editor -> RuleEditor(
                prefill = r.category,
                categories = categories,
                transactions = transactions,
                existing = userRules,
                onClose = ::back,
                onSave = { keyword, category ->
                    viewModel.addRule(keyword, category)
                    route = Route.Category(category)
                }
            )
        }
    }
}

@Composable
private fun NavAppBar(title: String, icon: ImageVector, description: String, onNav: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onNav) { Icon(icon, contentDescription = description) }
        Text(title, style = PungaType.titleLg, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CategoryAvatar(category: String, size: Int = 40) {
    Box(
        Modifier.size(size.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.shapes.medium),
        contentAlignment = Alignment.Center
    ) {
        Icon(categoryIcon(category), null, tint = categoryColor(category), modifier = Modifier.size((size * 0.55f).dp))
    }
}

// ---------- Lista categoriilor ----------

@Composable
private fun ColumnScope.CategoriesList(
    categories: List<String>,
    suggestions: List<RuleSuggestion>,
    onAcceptSuggestion: (RuleSuggestion) -> Unit,
    onDismissSuggestion: (RuleSuggestion) -> Unit,
    ruleCount: (String) -> Int,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    onAdd: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    NavAppBar("Categorii și reguli", Icons.AutoMirrored.Rounded.ArrowBack, "Înapoi", onBack)
    Box(Modifier.weight(1f)) {
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp)) {
            // Reguli învățate din corecturile tale, de confirmat
            if (suggestions.isNotEmpty()) {
                item {
                    Text(
                        "Reguli sugerate",
                        style = PungaType.label,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                    )
                }
                items(suggestions, key = { it.id }) { suggestion ->
                    SuggestionCard(
                        suggestion = suggestion,
                        onAccept = { onAcceptSuggestion(suggestion) },
                        onDismiss = { onDismissSuggestion(suggestion) }
                    )
                    Spacer(Modifier.height(8.dp))
                }
                item {
                    Text(
                        "Categorii",
                        style = PungaType.label,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 8.dp)
                    )
                }
            }
            item {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
                    border = BorderStroke(1.dp, colors.outlineVariant)
                ) {
                    Column {
                        categories.forEachIndexed { index, name ->
                            if (index > 0) HorizontalDivider(Modifier.padding(start = 68.dp), color = colors.outlineVariant)
                            Row(
                                Modifier.fillMaxWidth().clickable { onOpen(name) }
                                    .heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CategoryAvatar(name)
                                Column(Modifier.weight(1f)) {
                                    Text(name, style = PungaType.body.copy(fontWeight = FontWeight.Bold))
                                    Text(rulesText(ruleCount(name)), style = PungaType.bodySm, color = colors.onSurfaceVariant)
                                }
                                Icon(Icons.Rounded.ChevronRight, null, tint = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = onAdd,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            icon = { Icon(Icons.Rounded.Add, null) },
            text = { Text("Regulă") }
        )
    }
}

// Card pentru o regulă sugerată: „cuvânt” → categorie, cu Creează / Ignoră
@Composable
private fun SuggestionCard(suggestion: RuleSuggestion, onAccept: () -> Unit, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val detail = "din ${suggestion.corrections} corecturi" + when (suggestion.affected) {
        0 -> ""
        1 -> " · corectează o tranzacție"
        else -> " · corectează ${transactionsText(suggestion.affected)}"
    }
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.secondaryContainer)
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CategoryAvatar(suggestion.category)
                Column(Modifier.weight(1f)) {
                    Text(
                        "„${suggestion.keyword}” \u2192 ${suggestion.category}",
                        style = PungaType.body.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSecondaryContainer
                    )
                    Text(detail, style = PungaType.bodySm, color = colors.onSecondaryContainer)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Ignoră") }
                TextButton(onClick = onAccept) { Text("Creează regula") }
            }
        }
    }
}

// ---------- Regulile unei categorii ----------

@Composable
private fun ColumnScope.CategoryRules(
    category: String,
    rules: List<RuleItem>,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onDelete: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var toDelete by remember { mutableStateOf<String?>(null) }

    NavAppBar(category, Icons.AutoMirrored.Rounded.ArrowBack, "Înapoi", onBack)
    LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
        item {
            Text(
                "${rulesText(rules.size)} · regulile tale au prioritate față de cele implicite și față de model.",
                style = PungaType.bodySm, color = colors.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
        if (rules.isEmpty()) {
            item {
                Text("Nicio regulă pentru această categorie.", style = PungaType.body, color = colors.onSurfaceVariant)
            }
        } else {
            item {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
                    border = BorderStroke(1.dp, colors.outlineVariant)
                ) {
                    Column {
                        rules.forEachIndexed { index, rule ->
                            if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = colors.outlineVariant)
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 16.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                                    Text(rule.keyword, style = PungaType.body.copy(fontFamily = FontFamily.Monospace))
                                    Text(
                                        if (rule.isUser) "Regula ta" else "Implicită",
                                        style = PungaType.caption, color = colors.onSurfaceVariant
                                    )
                                }
                                if (rule.isUser) {
                                    IconButton(onClick = { toDelete = rule.keyword }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Șterge regula ${rule.keyword}")
                                    }
                                } else {
                                    Icon(
                                        Icons.Rounded.Lock, contentDescription = "Regulă implicită, nu se poate șterge",
                                        tint = colors.onSurfaceVariant, modifier = Modifier.padding(end = 14.dp).size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            OutlinedButton(
                onClick = onAdd,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp).height(48.dp)
            ) {
                Icon(Icons.Rounded.Add, null)
                Spacer(Modifier.width(8.dp))
                Text("Adaugă regulă")
            }
        }
    }

    toDelete?.let { keyword ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Ștergi regula „$keyword”?") },
            text = { Text("Tranzacțiile deja categorisate rămân cum sunt. Importurile noi nu vor mai folosi regula.") },
            confirmButton = { TextButton(onClick = { onDelete(keyword); toDelete = null }) { Text("Șterge") } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Anulează") } }
        )
    }
}

// ---------- Regulă nouă ----------

@Composable
private fun ColumnScope.RuleEditor(
    prefill: String?,
    categories: List<String>,
    transactions: List<Transaction>,
    existing: List<CategoryRule>,
    onClose: () -> Unit,
    onSave: (keyword: String, category: String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var keyword by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(prefill ?: categories.first()) }
    var menuOpen by remember { mutableStateOf(false) }

    val key = keyword.trim().lowercase()
    val valid = key.length >= 2
    val matches = remember(key, transactions) {
        if (!valid) emptyList()
        else transactions
            .filter { it.type != TransactionType.INCOME && it.merchant.lowercase().contains(key) }
            .sortedByDescending { it.date }
    }
    val replaces = existing.firstOrNull { it.keyword == key }

    NavAppBar("Regulă nouă", Icons.Rounded.Close, "Închide", onClose)
    Column(
        Modifier.weight(1f).verticalScroll(rememberScrollState()).imePadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            "Când descrierea din extras conține cuvântul, tranzacția intră automat în categorie. Regulile tale au prioritate față de model.",
            style = PungaType.body, color = colors.onSurfaceVariant
        )

        OutlinedTextField(
            value = keyword,
            onValueChange = { keyword = it },
            label = { Text("Dacă descrierea conține") },
            placeholder = { Text("de exemplu: bolt") },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
            supportingText = {
                when {
                    keyword.isNotEmpty() && !valid -> Text("Scrie cel puțin 2 litere.")
                    replaces != null && replaces.category != category ->
                        Text("Există deja o regulă pentru acest cuvânt (${replaces.category}); va fi înlocuită.")
                }
            }
        )

        Icon(
            Icons.Rounded.South, null, tint = colors.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        Box {
            Surface(
                onClick = { menuOpen = true },
                shape = MaterialTheme.shapes.medium,
                color = Color.Transparent,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Pune în categoria", style = PungaType.caption, color = colors.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CategoryAvatar(category, size = 28)
                            Text(category, style = PungaType.body.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                    Icon(Icons.Rounded.ArrowDropDown, null)
                }
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                categories.forEach { name ->
                    DropdownMenuItem(text = { Text(name) }, onClick = { category = name; menuOpen = false })
                }
            }
        }

        // Previzualizare: ce tranzacții prinde regula acum
        Card(
            Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
            border = BorderStroke(1.dp, colors.outlineVariant)
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    if (valid) "Se potrivește acum cu ${transactionsText(matches.size)}" else "Scrie un cuvânt ca să vezi potrivirile",
                    style = PungaType.caption, color = colors.onSurfaceVariant
                )
                matches.take(5).forEach { tx ->
                    Row(
                        Modifier.fillMaxWidth().padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            tx.merchant,
                            style = PungaType.bodySm.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                        )
                        Text("\u2212${tx.amount.format()}", style = PungaType.amountRow)
                    }
                }
                if (matches.size > 5) {
                    Text("și încă ${matches.size - 5}", style = PungaType.caption, color = colors.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
                }
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onClose) { Text("Anulează") }
            Button(onClick = { onSave(key, category) }, enabled = valid, modifier = Modifier.height(48.dp)) {
                Text("Salvează regula")
            }
        }
    }
}