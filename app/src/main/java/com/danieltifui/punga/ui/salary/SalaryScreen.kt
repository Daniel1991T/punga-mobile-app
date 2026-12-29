package com.danieltifui.punga.ui.salary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.danieltifui.punga.domain.model.Money
import com.danieltifui.punga.domain.salary.Allocation
import com.danieltifui.punga.domain.salary.SalaryMonth
import com.danieltifui.punga.domain.salary.SalarySplitter
import com.danieltifui.punga.domain.salary.SplitKind
import com.danieltifui.punga.domain.salary.SplitRule
import com.danieltifui.punga.domain.salary.parseAmount
import com.danieltifui.punga.domain.salary.percentText
import com.danieltifui.punga.ui.theme.PungaType
import java.math.BigDecimal
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ro: Locale = Locale.forLanguageTag("ro-RO")

private fun YearMonth.label(): String =
    format(DateTimeFormatter.ofPattern("LLLL yyyy", ro)).replaceFirstChar { it.uppercase() }

private fun YearMonth.monthName(): String = format(DateTimeFormatter.ofPattern("LLLL", ro))

// Cele trei părți ale ecranului
private enum class SalaryTab(val label: String) { Month("Lună"), Total("Total"), Rules("Reguli") }

@Composable
fun SalaryScreen(
    modifier: Modifier = Modifier,
    viewModel: SalaryViewModel = hiltViewModel()
) {
    val rules by viewModel.rules.collectAsStateWithLifecycle()
    val months by viewModel.months.collectAsStateWithLifecycle()
    val selected by viewModel.selected.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    var tab by rememberSaveable { mutableStateOf(SalaryTab.Month) }

    Column(modifier.fillMaxSize()) {
        Text(
            "Salariu", style = PungaType.titleLg,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 12.dp)
        )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            SalaryTab.entries.forEachIndexed { index, t ->
                SegmentedButton(
                    selected = tab == t,
                    onClick = { tab = t },
                    shape = SegmentedButtonDefaults.itemShape(index, SalaryTab.entries.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = colors.primaryContainer,
                        activeContentColor = colors.onPrimaryContainer
                    )
                ) { Text(t.label, style = PungaType.label) }
            }
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (tab) {
                SalaryTab.Month -> MonthTab(
                    month = selected,
                    data = months.firstOrNull { it.month == selected },
                    rules = rules,
                    viewModel = viewModel,
                    onOpenRules = { tab = SalaryTab.Rules }
                )
                SalaryTab.Total -> TotalTab(months)
                SalaryTab.Rules -> RulesTab(rules, viewModel)
            }
        }
    }
}

// ---------- Lună ----------

@Composable
private fun MonthTab(
    month: YearMonth,
    data: SalaryMonth?,
    rules: List<SplitRule>,
    viewModel: SalaryViewModel,
    onOpenRules: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var editSalary by remember { mutableStateOf(false) }
    var editAllocation by remember { mutableStateOf<Allocation?>(null) }
    var confirmRecalculate by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    MonthSelector(month.label(), onBack = viewModel::previousMonth, onForward = viewModel::nextMonth)

    if (data == null) {
        NewMonthCard(month, rules, onSave = { viewModel.saveSalary(month, it) }, onOpenRules = onOpenRules)
        return
    }

    SalaryCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Salariul din ${month.monthName()}", style = PungaType.bodySm, color = colors.onSurfaceVariant)
                AmountText(data.income, PungaType.amountLg)
            }
            IconButton(onClick = { editSalary = true }) {
                Icon(Icons.Rounded.Edit, contentDescription = "Schimbă salariul")
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 12.dp), color = colors.outlineVariant)
        if (data.allocations.isEmpty()) {
            Text(
                "Luna a fost salvată fără reguli. Adaugă reguli, apoi apasă „Împarte din nou”.",
                style = PungaType.bodySm, color = colors.onSurfaceVariant
            )
        }
        data.allocations.forEach { a ->
            AllocationRow(
                name = a.name,
                detail = listOfNotNull(a.rule?.description, if (a.edited) "modificat de tine" else null)
                    .joinToString(" · ").ifEmpty { null },
                amount = a.amount,
                onClick = { editAllocation = a }
            )
        }
        UnallocatedRow(data.unallocated)
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton(onClick = { confirmDelete = true }) { Text("Șterge luna", color = colors.error) }
        TextButton(onClick = {
            // Sumele schimbate de mână se pierd: întrebăm doar dacă există
            if (data.allocations.any { it.edited }) confirmRecalculate = true else viewModel.recalculate(data)
        }) { Text("Împarte din nou după reguli") }
    }
    Text(
        "Atinge o categorie ca să-i schimbi suma doar pentru luna aceasta. Regulile rămân neschimbate.",
        style = PungaType.caption, color = colors.onSurfaceVariant
    )

    if (editSalary) {
        AmountDialog(
            title = "Salariul din ${month.monthName()}",
            initial = data.income,
            note = "Salariul se împarte din nou după regulile de acum.",
            onDismiss = { editSalary = false },
            onSave = { text -> viewModel.saveSalary(month, text).also { if (it == null) editSalary = false } }
        )
    }
    editAllocation?.let { a ->
        AmountDialog(
            title = a.name,
            initial = a.amount,
            note = "Doar pentru ${month.monthName()}.",
            onDismiss = { editAllocation = null },
            onSave = { text -> viewModel.editAllocation(a.id, text).also { if (it == null) editAllocation = null } }
        )
    }
    if (confirmRecalculate) {
        ConfirmDialog(
            title = "Împarți din nou?",
            text = "Sumele schimbate de tine în ${month.monthName()} se înlocuiesc cu cele din regulile de acum.",
            confirm = "Împarte din nou",
            onConfirm = { viewModel.recalculate(data); confirmRecalculate = false },
            onDismiss = { confirmRecalculate = false }
        )
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "Ștergi ${month.monthName()}?",
            text = "Salariul și împărțirea lunii dispar și din Total. Extrasele și tranzacțiile rămân neatinse.",
            confirm = "Șterge",
            onConfirm = { viewModel.deleteMonth(month); confirmDelete = false },
            onDismiss = { confirmDelete = false }
        )
    }
}

// Luna fără salariu: câmpul de introdus și previzualizarea împărțirii
@Composable
private fun NewMonthCard(
    month: YearMonth,
    rules: List<SplitRule>,
    onSave: (String) -> String?,
    onOpenRules: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var text by rememberSaveable(month) { mutableStateOf("") }
    var error by remember(month) { mutableStateOf<String?>(null) }
    val income = parseAmount(text)

    SalaryCard {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it; error = null },
            label = { Text("Salariul din ${month.monthName()}") },
            suffix = { Text("lei") },
            singleLine = true,
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        )

        if (rules.isEmpty()) {
            Text(
                "Nu ai încă reguli de împărțire. Stabilește-le o dată, de exemplu Economii 10% sau Chirie 1.500 lei.",
                style = PungaType.bodySm, color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp)
            )
            TextButton(onClick = onOpenRules) { Text("Stabilește regulile") }
            return@SalaryCard
        }

        // Previzualizare: cum s-ar împărți suma scrisă
        if (income != null) {
            val preview = SalarySplitter.split(income, rules)
            Spacer(Modifier.height(8.dp))
            preview.forEach { AllocationRow(it.name, it.rule?.description, it.amount, onClick = null) }
            UnallocatedRow(income - Money(preview.sumOf { it.amount.minorUnits }))
        }
        Button(
            onClick = { error = onSave(text) },
            enabled = text.isNotBlank(),
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(48.dp)
        ) { Text("Salvează și împarte") }
    }
}

// ---------- Total ----------

@Composable
private fun TotalTab(months: List<SalaryMonth>) {
    val colors = MaterialTheme.colorScheme
    if (months.isEmpty()) {
        Text(
            "Aici vezi cât s-a strâns pe fiecare categorie, după ce salvezi salariul din cel puțin o lună.",
            style = PungaType.body, color = colors.onSurfaceVariant
        )
        return
    }
    val years = months.map { it.month.year }.distinct().sortedDescending()
    var year by rememberSaveable { mutableStateOf<Int?>(null) }      // null = toți anii
    val shown = months.filter { year == null || it.month.year == year }
    val income = Money(shown.sumOf { it.income.minorUnits })
    val unallocated = Money(shown.sumOf { it.unallocated.minorUnits })

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = year == null, onClick = { year = null }, label = { Text("Toți anii") })
        years.forEach { y -> FilterChip(selected = year == y, onClick = { year = y }, label = { Text("$y") }) }
    }

    SalaryCard {
        Text(
            if (shown.size == 1) "Salariu · o lună" else "Salarii · ${shown.size} luni",
            style = PungaType.bodySm, color = colors.onSurfaceVariant
        )
        AmountText(income, PungaType.amountLg)
        HorizontalDivider(Modifier.padding(vertical = 12.dp), color = colors.outlineVariant)
        SalarySplitter.totals(shown).forEach { t ->
            val months = if (t.months == 1) "o lună" else "${t.months} luni"
            AllocationRow(t.name, "$months · ${shareText(t.amount, income)} din salarii", t.amount, onClick = null)
        }
        UnallocatedRow(unallocated)
    }
}

// Ce parte din salarii e suma: „12,5%”
private fun shareText(part: Money, whole: Money): String {
    if (whole.minorUnits <= 0) return "0%"
    val hundredths = BigDecimal.valueOf(part.minorUnits * 10_000)
        .divide(BigDecimal.valueOf(whole.minorUnits), 0, java.math.RoundingMode.HALF_UP).toLong()
    // Afișăm cu cel mult o zecimală
    return percentText((hundredths + 5) / 10 * 10)
}

// ---------- Reguli ----------

@Composable
private fun RulesTab(rules: List<SplitRule>, viewModel: SalaryViewModel) {
    val colors = MaterialTheme.colorScheme
    var editing by remember { mutableStateOf<SplitRule?>(null) }
    var adding by remember { mutableStateOf(false) }
    val percentSum = rules.filter { it.kind == SplitKind.PERCENT }.sumOf { it.value }
    val fixedSum = Money(rules.filter { it.kind == SplitKind.FIXED }.sumOf { it.value })

    Text(
        "Procentele se calculează din tot salariul. Lunile deja salvate nu se schimbă când modifici regulile.",
        style = PungaType.bodySm, color = colors.onSurfaceVariant
    )

    if (rules.isNotEmpty()) {
        SalaryCard {
            Text(
                "Procente: ${percentText(percentSum)} · Sume fixe: ${fixedSum.format()} lei",
                style = PungaType.label,
                color = if (percentSum > 10_000) colors.error else colors.onSurface
            )
            if (percentSum > 10_000) {
                Text("Procentele trec de 100%.", style = PungaType.bodySm, color = colors.error)
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = colors.outlineVariant)
            rules.forEachIndexed { index, rule ->
                Row(
                    Modifier.fillMaxWidth().clickable { editing = rule }.heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(rule.name, style = PungaType.body.copy(fontWeight = FontWeight.Bold))
                        Text(
                            if (rule.kind == SplitKind.PERCENT) "${rule.description} din salariu" else "${rule.description} pe lună",
                            style = PungaType.bodySm, color = colors.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { viewModel.moveRule(rule.id, -1) }, enabled = index > 0) {
                        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Mută ${rule.name} mai sus")
                    }
                    IconButton(onClick = { viewModel.moveRule(rule.id, +1) }, enabled = index < rules.lastIndex) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Mută ${rule.name} mai jos")
                    }
                }
            }
        }
    }

    Button(onClick = { adding = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
        Icon(Icons.Rounded.Add, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Adaugă categorie")
    }

    if (adding) {
        RuleDialog(
            rule = null,
            onDismiss = { adding = false },
            onSave = { name, kind, value -> viewModel.saveRule(null, name, kind, value).also { if (it == null) adding = false } },
            onDelete = null
        )
    }
    editing?.let { rule ->
        RuleDialog(
            rule = rule,
            onDismiss = { editing = null },
            onSave = { name, kind, value -> viewModel.saveRule(rule.id, name, kind, value).also { if (it == null) editing = null } },
            onDelete = { viewModel.deleteRule(rule.id); editing = null }
        )
    }
}

@Composable
private fun RuleDialog(
    rule: SplitRule?,
    onDismiss: () -> Unit,
    onSave: (name: String, kind: SplitKind, value: String) -> String?,
    onDelete: (() -> Unit)?
) {
    val colors = MaterialTheme.colorScheme
    var name by remember { mutableStateOf(rule?.name.orEmpty()) }
    var kind by remember { mutableStateOf(rule?.kind ?: SplitKind.PERCENT) }
    var value by remember {
        mutableStateOf(
            when {
                rule == null -> ""
                rule.kind == SplitKind.PERCENT -> percentText(rule.value).removeSuffix("%")
                else -> Money(rule.value).format()
            }
        )
    }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (rule == null) "Categorie nouă" else "Schimbă categoria") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40); error = null },
                    label = { Text("Nume") },
                    placeholder = { Text("de exemplu: Economii") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf(SplitKind.PERCENT to "Procent", SplitKind.FIXED to "Sumă fixă").forEachIndexed { index, (k, label) ->
                        SegmentedButton(
                            selected = kind == k,
                            onClick = { kind = k; error = null },
                            shape = SegmentedButtonDefaults.itemShape(index, 2),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = colors.primaryContainer,
                                activeContentColor = colors.onPrimaryContainer
                            )
                        ) { Text(label, style = PungaType.label) }
                    }
                }
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it; error = null },
                    label = { Text(if (kind == SplitKind.PERCENT) "Procent din salariu" else "Sumă pe lună") },
                    suffix = { Text(if (kind == SplitKind.PERCENT) "%" else "lei") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Șterge categoria", color = colors.error) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { error = onSave(name, kind, value) }) { Text("Salvează") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Anulează") } }
    )
}

// ---------- componente ----------

@Composable
private fun SalaryCard(content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column(Modifier.padding(20.dp), content = content)
    }
}

@Composable
private fun MonthSelector(label: String, onBack: () -> Unit, onForward: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onBack) { Icon(Icons.Rounded.ChevronLeft, contentDescription = "Luna anterioară") }
        Text(label, style = PungaType.titleLg)
        IconButton(onClick = onForward) { Icon(Icons.Rounded.ChevronRight, contentDescription = "Luna următoare") }
    }
}

@Composable
private fun AmountText(amount: Money, style: androidx.compose.ui.text.TextStyle) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(amount.format(), style = style)
        Spacer(Modifier.width(6.dp))
        Text("lei", style = PungaType.amountMd, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AllocationRow(name: String, detail: String?, amount: Money, onClick: (() -> Unit)?) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth()
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .heightIn(min = 52.dp).padding(vertical = 4.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "$name, ${amount.format()} lei" + (detail?.let { ", $it" } ?: "")
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, style = PungaType.body.copy(fontWeight = FontWeight.Bold))
            detail?.let { Text(it, style = PungaType.bodySm, color = colors.onSurfaceVariant) }
        }
        Text(amount.format(), style = PungaType.amountRow)
    }
}

// Ce a rămas nerepartizat; cu roșu dacă regulile cer mai mult decât salariul
@Composable
private fun UnallocatedRow(amount: Money) {
    val colors = MaterialTheme.colorScheme
    val over = amount.minorUnits < 0
    HorizontalDivider(Modifier.padding(vertical = 8.dp), color = colors.outlineVariant)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (over) "Depășit cu" else "Nerepartizat",
            style = PungaType.body, color = if (over) colors.error else colors.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            Money(kotlin.math.abs(amount.minorUnits)).format(),
            style = PungaType.amountRow, color = if (over) colors.error else colors.onSurfaceVariant
        )
    }
}

@Composable
private fun AmountDialog(
    title: String,
    initial: Money,
    note: String,
    onDismiss: () -> Unit,
    onSave: (String) -> String?
) {
    var text by remember { mutableStateOf(initial.format()) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; error = null },
                    suffix = { Text("lei") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(note, style = PungaType.bodySm, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = { error = onSave(text) }) { Text("Salvează") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Anulează") } }
    )
}

@Composable
private fun ConfirmDialog(title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Anulează") } }
    )
}
