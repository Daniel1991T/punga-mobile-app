package com.danieltifui.punga.ui.importing

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.danieltifui.punga.domain.model.CategorySource   // verifică pachetul exact
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.ui.components.AiBadge
import com.danieltifui.punga.ui.format.formatSigned
import com.danieltifui.punga.ui.format.sizeText
import com.danieltifui.punga.ui.format.transactionsText
import com.danieltifui.punga.ui.summary.SummaryViewModel
import com.danieltifui.punga.ui.theme.PungaType
import com.danieltifui.punga.ui.transactions.TransactionsViewModel
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ro: Locale = Locale.forLanguageTag("ro-RO")

private fun YearMonth.label(): String =
    format(DateTimeFormatter.ofPattern("LLLL yyyy", ro)).replaceFirstChar { it.uppercase() }

private fun YearMonth.monthName(): String =
    format(DateTimeFormatter.ofPattern("LLLL", ro))

private fun merchantsText(n: Int): String = if (n == 1) "un comerciant nou" else "$n comercianți noi"

@Composable
fun ImportScreen(
    onClose: () -> Unit,
    onShowMonth: () -> Unit,
    onReview: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ImportViewModel = hiltViewModel(),
    summaryViewModel: SummaryViewModel = hiltViewModel(),
    transactionsViewModel: TransactionsViewModel = hiltViewModel()
) {
    val flow by viewModel.flow.collectAsStateWithLifecycle()
    val all by transactionsViewModel.all.collectAsStateWithLifecycle()
    var showSupported by remember { mutableStateOf(false) }

    // Poți alege unul sau mai multe PDF-uri (de exemplu, toate extrasele dintr-un an)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        viewModel.importPdfs(uris)
    }
    val pickPdf = { picker.launch(arrayOf("application/pdf")) }

    val running = flow is ImportFlow.Running || flow is ImportFlow.BatchRunning
    val close = { viewModel.reset(); onClose() }
    BackHandler(enabled = !running) { close() }

    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().height(64.dp).padding(start = 4.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = close, enabled = !running) {
                Icon(Icons.Rounded.Close, contentDescription = "Închide")
            }
            Text(
                when (flow) {
                    is ImportFlow.Done, is ImportFlow.BatchDone -> "Import finalizat"
                    is ImportFlow.BatchRunning -> "Import extrase"
                    else -> "Importă extras"
                },
                style = PungaType.titleLg
            )
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (val f = flow) {
                ImportFlow.Idle -> ChooseContent(all, pickPdf)
                is ImportFlow.Running -> RunningContent(f)
                is ImportFlow.Done -> DoneContent(
                    f, all,
                    onShow = {
                        f.result.month?.let(summaryViewModel::selectMonth)
                        viewModel.reset()
                        onShowMonth()
                    },
                    onReview = {
                        f.result.month?.let(summaryViewModel::selectMonth)
                        viewModel.reset()
                        onReview()
                    }
                )
                is ImportFlow.Failed -> FailedContent(f, pickPdf, onSupported = { showSupported = true })
                is ImportFlow.BatchRunning -> BatchRunningContent(f)
                is ImportFlow.BatchDone -> BatchDoneContent(
                    f,
                    onShow = { month ->
                        summaryViewModel.selectMonth(month)
                        viewModel.reset()
                        onShowMonth()
                    },
                    onClose = close
                )
            }
        }
    }

    if (showSupported) {
        AlertDialog(
            onDismissRequest = { showSupported = false },
            title = { Text("Ce extrase sunt acceptate?") },
            text = {
                Text("Acum aplicația citește extrasele de cont BRD, în format PDF, descărcate din aplicația băncii. Trebuie să aibă text care poate fi selectat, nu să fie poze sau scanări.")
            },
            confirmButton = { TextButton(onClick = { showSupported = false }) { Text("Închide") } }
        )
    }
}

// ---------- 2a · Alegere ----------

@Composable
private fun ChooseContent(all: List<Transaction>, onPick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val months = remember(all) {
        all.groupBy { YearMonth.from(it.date) }.entries.sortedByDescending { it.key }.take(5)
    }

    ImportCard(
        contentPadding = PaddingValues(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconCircle(Icons.Rounded.PictureAsPdf, colors.primaryContainer, colors.onPrimaryContainer)
        Spacer(Modifier.height(16.dp))
        Text("Alege extrasele de cont", style = PungaType.titleMd)
        Spacer(Modifier.height(4.dp))
        Text(
            "PDF-urile lunare descărcate din aplicația băncii. Poți alege mai multe deodată. Acum funcționează cu extrasele BRD.",
            style = PungaType.bodySm, color = colors.onSurfaceVariant, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        AccentButton("Alege fișiere PDF", Icons.Rounded.FolderOpen, onPick)
    }

    Row(
        Modifier.fillMaxWidth().background(colors.surfaceContainerHigh, MaterialTheme.shapes.medium).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Rounded.Lock, null, tint = colors.primary, modifier = Modifier.size(22.dp))
        Text(
            "Extrasul e citit și categorisit pe telefon, de un model local. Nu trimitem nimic pe internet.",
            style = PungaType.bodySm
        )
    }

    if (months.isNotEmpty()) {
        Text("Importate recent", style = PungaType.label, color = colors.onSurfaceVariant)
        ImportCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
            months.forEachIndexed { index, (month, list) ->
                if (index > 0) HorizontalDivider(color = colors.outlineVariant)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 64.dp)
                        .semantics(mergeDescendants = true) {
                            contentDescription = "${month.label()}, ${transactionsText(list.size)}, importat"
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Description, null, tint = colors.onSurfaceVariant)
                    Column(Modifier.weight(1f)) {
                        Text(month.label(), style = PungaType.body.copy(fontWeight = FontWeight.Bold))
                        Text(transactionsText(list.size), style = PungaType.bodySm, color = colors.onSurfaceVariant)
                    }
                    Icon(Icons.Rounded.CheckCircle, null, tint = colors.tertiary, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

// ---------- 2b · Progres ----------

private enum class StepState { Done, Active, Pending }

private fun stepState(number: Int, current: Int) = when {
    current > number -> StepState.Done
    current == number -> StepState.Active
    else -> StepState.Pending
}

@Composable
private fun RunningContent(f: ImportFlow.Running) {
    val colors = MaterialTheme.colorScheme
    val p = f.progress

    FileCard(f.file)

    ImportCard(contentPadding = PaddingValues(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            StepRow(
                1, "Citesc extrasul",
                p.readDetail ?: if (p.step == 1) "Citesc fișierul…" else null,
                stepState(1, p.step)
            )
            StepRow(
                2, "Găsesc tranzacțiile",
                p.findDetail ?: if (p.step == 2) "Caut tranzacțiile…" else null,
                stepState(2, p.step)
            )
            StepRow(3, "Categorizez", p.categorizeDetail, stepState(3, p.step)) {
                if (p.aiRunning) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth()
                            .background(colors.secondaryContainer, MaterialTheme.shapes.small)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Memory, null, tint = colors.onSecondaryContainer, modifier = Modifier.size(20.dp))
                        Text(
                            "Modelul local analizează ${merchantsText(p.aiMerchants)}…",
                            style = PungaType.bodySm, color = colors.onSecondaryContainer
                        )
                    }
                    LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp))
                    Text(
                        "Poate dura jumătate de minut",
                        style = PungaType.caption, color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.WifiOff, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            "Merge și fără internet · procesat pe telefon",
            style = PungaType.caption, color = colors.onSurfaceVariant
        )
    }
}

@Composable
private fun StepRow(
    number: Int,
    title: String,
    detail: String?,
    state: StepState,
    extra: @Composable ColumnScope.() -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val (background, foreground) = when (state) {
        StepState.Done -> colors.tertiary to colors.onTertiary
        StepState.Active -> colors.primary to colors.onPrimary
        StepState.Pending -> colors.surfaceContainerHighest to colors.onSurfaceVariant
    }
    val spokenState = when (state) {
        StepState.Done -> "terminat"
        StepState.Active -> "în curs"
        StepState.Pending -> "în așteptare"
    }
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { stateDescription = spokenState },
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.size(28.dp).background(background, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (state == StepState.Done) {
                Icon(Icons.Rounded.Check, null, tint = foreground, modifier = Modifier.size(18.dp))
            } else {
                Text("$number", style = PungaType.caption.copy(fontWeight = FontWeight.Bold), color = foreground)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = PungaType.body.copy(fontWeight = FontWeight.Bold),
                color = if (state == StepState.Pending) colors.onSurfaceVariant else colors.onSurface
            )
            if (detail != null) Text(detail, style = PungaType.bodySm, color = colors.onSurfaceVariant)
            extra()
        }
    }
}

// ---------- 2c · Rezultat ----------

@Composable
private fun DoneContent(
    f: ImportFlow.Done,
    all: List<Transaction>,
    onShow: () -> Unit,
    onReview: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val r = f.result
    val month = r.month
    val reviewCount = if (month == null) 0 else all.count {
        it.categorySource == CategorySource.AI && YearMonth.from(it.date) == month
    }

    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconCircle(Icons.Rounded.TaskAlt, colors.tertiaryContainer, colors.onTertiaryContainer)
        Spacer(Modifier.height(12.dp))
        Text("${transactionsText(r.totalCount)} găsite", style = PungaType.titleLg)
        Text(
            listOfNotNull(month?.label(), "BRD").joinToString(" · "),
            style = PungaType.body, color = colors.onSurfaceVariant
        )
        if (r.newCount < r.totalCount) {
            Text(
                "${r.newCount} noi · restul erau deja importate",
                style = PungaType.bodySm, color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }

    if (r.totalsMatch) {
        Banner(colors.tertiaryContainer, colors.onTertiaryContainer, Icons.Rounded.CheckCircle) {
            Text("Totalul se potrivește cu extrasul", style = PungaType.body.copy(fontWeight = FontWeight.Bold), color = colors.onTertiaryContainer)
            r.expenses?.let {
                Text("${it.format()} lei cheltuiți — exact cât scrie în PDF.", style = PungaType.bodySm, color = colors.onTertiaryContainer)
            }
        }
    } else {
        Banner(colors.errorContainer, colors.onErrorContainer, Icons.Rounded.Error) {
            Text("Totalul nu se potrivește cu extrasul", style = PungaType.body.copy(fontWeight = FontWeight.Bold), color = colors.onErrorContainer)
            Text("Verifică tranzacțiile lunii înainte să te bazezi pe cifre.", style = PungaType.bodySm, color = colors.onErrorContainer)
        }
    }

    ImportCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
        r.expenses?.let { KeyValueRow("Cheltuieli", "${it.format()} lei", r.expensesMatch) }
        HorizontalDivider(color = colors.outlineVariant)
        r.income?.let { KeyValueRow("Încasări", "${it.format()} lei", r.incomeMatch) }
        HorizontalDivider(color = colors.outlineVariant)
        r.net?.let { KeyValueRow("Sold net", "${it.formatSigned()} lei", r.balanceMatch) }
    }

    val aiCount = r.aiCategorized ?: 0
    if (aiCount > 0) {
        ImportCard {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AiBadge()
                Column(Modifier.weight(1f)) {
                    Text(
                        if (aiCount == 1) "Un comerciant categorisit de model"
                        else "$aiCount comercianți categorisiți de model",
                        style = PungaType.body.copy(fontWeight = FontWeight.Bold)
                    )
                    val names = r.aiMerchants.joinToString(", ")
                    Text(
                        if (names.isEmpty()) "Aruncă o privire." else "$names. Aruncă o privire.",
                        style = PungaType.bodySm, color = colors.onSurfaceVariant
                    )
                }
            }
        }
    }

    r.aiError?.let {
        Banner(colors.errorContainer, colors.onErrorContainer, Icons.Rounded.Error) {
            Text(it, style = PungaType.bodySm, color = colors.onErrorContainer)
        }
    }

    if (month != null) {
        AccentButton("Vezi ${month.monthName()}", null, onShow)
    }
    if (reviewCount > 0) {
        TextButton(onClick = onReview, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(
                if (reviewCount == 1) "Verifică tranzacția categorisită de AI"
                else "Verifică cele $reviewCount tranzacții",
                style = PungaType.label
            )
        }
    }
}

@Composable
private fun KeyValueRow(label: String, value: String, ok: Boolean?) {
    val colors = MaterialTheme.colorScheme
    val spoken = "$label $value" + when (ok) {
        true -> ", se potrivește cu extrasul"
        false -> ", nu se potrivește cu extrasul"
        null -> ""
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).semantics(mergeDescendants = true) { contentDescription = spoken },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = PungaType.body, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = PungaType.amountRow)
        if (ok != null) {
            Spacer(Modifier.width(8.dp))
            Icon(
                if (ok) Icons.Rounded.Check else Icons.Rounded.Error, null,
                tint = if (ok) colors.tertiary else colors.error,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// ---------- 2d · Eroare ----------

@Composable
private fun FailedContent(f: ImportFlow.Failed, onPick: () -> Unit, onSupported: () -> Unit) {
    val colors = MaterialTheme.colorScheme

    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconCircle(Icons.Rounded.FindInPage, colors.surfaceContainerHighest, colors.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Text(
            if (f.notRecognized) "N-am recunoscut acest PDF" else "Importul nu a reușit",
            style = PungaType.titleLg, textAlign = TextAlign.Center
        )
        Text(
            if (f.notRecognized)
                "Nu pare un extras de cont BRD, sau e o imagine scanată fără text. Nu s-a salvat nimic."
            else "S-a întâmplat o eroare la citire. Nu s-a salvat nimic din acest fișier.",
            style = PungaType.body, color = colors.onSurfaceVariant, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp)
        )
    }

    Banner(colors.errorContainer, colors.onErrorContainer, Icons.Rounded.Error) {
        f.file?.let { Text(it.name, style = PungaType.body.copy(fontWeight = FontWeight.Bold), color = colors.onErrorContainer) }
        Text(f.message, style = PungaType.bodySm, color = colors.onErrorContainer)
    }

    if (f.notRecognized) {
        ImportCard {
            Text("Ce poți încerca", style = PungaType.titleMd.copy(fontSize = androidx.compose.ui.unit.TextUnit.Unspecified))
            Spacer(Modifier.height(8.dp))
            TipRow(Icons.Rounded.Download, "Descarcă extrasul din aplicația BRD ca PDF, nu ca poză.")
            TipRow(Icons.Rounded.DateRange, "Alege extrasul lunar complet, nu un fragment.")
        }
    }

    AccentButton("Alege alt fișier", Icons.Rounded.FolderOpen, onPick)
    TextButton(onClick = onSupported, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text("Ce extrase sunt acceptate?", style = PungaType.label)
    }
}

@Composable
private fun TipRow(icon: ImageVector, text: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, style = PungaType.body, modifier = Modifier.weight(1f))
    }
}

// ---------- 2e · Mai multe extrase ----------

@Composable
private fun BatchRunningContent(f: ImportFlow.BatchRunning) {
    val colors = MaterialTheme.colorScheme
    ImportCard(contentPadding = PaddingValues(20.dp)) {
        if (f.file != null) {
            Text("Extras ${f.index} din ${f.total}", style = PungaType.titleMd)
            Text(
                f.file.name, style = PungaType.bodySm, color = colors.onSurfaceVariant, maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            // Progresul arată fișierele terminate
            LinearProgressIndicator(
                progress = { (f.index - 1).toFloat() / f.total },
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
            )
        } else {
            Text("Am citit toate cele ${f.total} extrase", style = PungaType.titleMd)
            if (f.aiRunning) {
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth()
                        .background(colors.secondaryContainer, MaterialTheme.shapes.small)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Memory, null, tint = colors.onSecondaryContainer, modifier = Modifier.size(20.dp))
                    Text(
                        "Modelul local analizează ${merchantsText(f.aiMerchants)}…",
                        style = PungaType.bodySm, color = colors.onSecondaryContainer
                    )
                }
            }
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 16.dp))
        }
    }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.WifiOff, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Merge și fără internet · procesat pe telefon", style = PungaType.caption, color = colors.onSurfaceVariant)
    }
}

@Composable
private fun BatchDoneContent(f: ImportFlow.BatchDone, onShow: (YearMonth) -> Unit, onClose: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val imported = f.items.filter { it.error == null }
    val failed = f.items.size - imported.size
    val newCount = imported.sumOf { it.newCount }
    val latest = imported.mapNotNull { it.month }.maxOrNull()

    Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        IconCircle(Icons.Rounded.TaskAlt, colors.tertiaryContainer, colors.onTertiaryContainer)
        Spacer(Modifier.height(12.dp))
        Text(
            if (imported.size == 1) "Un extras importat" else "${imported.size} extrase importate",
            style = PungaType.titleLg
        )
        Text(
            "${transactionsText(newCount)} noi" + if (failed > 0) " · $failed nerecunoscute" else "",
            style = PungaType.body, color = colors.onSurfaceVariant
        )
    }

    // Câte un rând pe fișier: luna, câte tranzacții noi, dacă totalul se potrivește
    ImportCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
        f.items.forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider(color = colors.outlineVariant)
            BatchRow(item)
        }
    }

    val aiCount = f.aiCategorized ?: 0
    if (aiCount > 0) {
        ImportCard {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AiBadge()
                Text(
                    if (aiCount == 1) "Un comerciant categorisit de model. Aruncă o privire în Tranzacții."
                    else "$aiCount comercianți categorisiți de model. Aruncă o privire în Tranzacții.",
                    style = PungaType.bodySm, modifier = Modifier.weight(1f)
                )
            }
        }
    }
    f.aiError?.let {
        Banner(colors.errorContainer, colors.onErrorContainer, Icons.Rounded.Error) {
            Text(it, style = PungaType.bodySm, color = colors.onErrorContainer)
        }
    }

    if (latest != null) AccentButton("Vezi ${latest.monthName()}", null) { onShow(latest) }
    TextButton(onClick = onClose, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text("Gata", style = PungaType.label)
    }
}

@Composable
private fun BatchRow(item: BatchItem) {
    val colors = MaterialTheme.colorScheme
    val ok = item.error == null
    val title = item.month?.label() ?: item.file.name
    val detail = when {
        !ok -> item.error.orEmpty()
        item.newCount == 0 -> "Era deja importat"
        else -> "${item.newCount} noi din ${item.totalCount} · " +
                if (item.totalsMatch) "totalul se potrivește" else "totalul NU se potrivește"
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).semantics(mergeDescendants = true) {
            contentDescription = "$title, $detail"
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val good = ok && (item.totalsMatch || item.newCount == 0)
        Icon(
            if (good) Icons.Rounded.CheckCircle else Icons.Rounded.Error, null,
            tint = if (good) colors.tertiary else colors.error,
            modifier = Modifier.size(22.dp)
        )
        Column(Modifier.weight(1f)) {
            Text(title, style = PungaType.body.copy(fontWeight = FontWeight.Bold), maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Text(detail, style = PungaType.bodySm, color = colors.onSurfaceVariant)
        }
    }
}

// ---------- componente comune ----------

@Composable
private fun FileCard(file: ImportFile) {
    val colors = MaterialTheme.colorScheme
    ImportCard {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(40.dp).background(colors.surfaceContainerHighest, MaterialTheme.shapes.medium),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.PictureAsPdf, null, tint = colors.primary, modifier = Modifier.size(22.dp)) }
            Column(Modifier.weight(1f)) {
                Text(file.name, style = PungaType.body.copy(fontWeight = FontWeight.Bold), maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                val detail = listOfNotNull(file.sizeBytes?.let(::sizeText), file.pages?.let { "$it pagini" })
                    .joinToString(" · ")
                if (detail.isNotEmpty()) Text(detail, style = PungaType.bodySm, color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ImportCard(
    contentPadding: PaddingValues = PaddingValues(16.dp),
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(contentPadding),
            horizontalAlignment = horizontalAlignment,
            content = content
        )
    }
}

@Composable
private fun IconCircle(icon: ImageVector, container: Color, tint: Color) {
    Box(Modifier.size(72.dp).background(container, CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(36.dp))
    }
}

@Composable
private fun Banner(
    container: Color,
    content: Color,
    icon: ImageVector,
    text: @Composable ColumnScope.() -> Unit
) {
    Row(
        Modifier.fillMaxWidth().background(container, MaterialTheme.shapes.medium).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = content, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f), content = text)
    }
}

@Composable
private fun AccentButton(text: String, icon: ImageVector?, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(containerColor = colors.secondary, contentColor = colors.onSecondary)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = PungaType.titleMd)
    }
}