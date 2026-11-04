package com.danieltifui.punga.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.danieltifui.punga.data.settings.ThemeMode
import com.danieltifui.punga.ui.ai.AiViewModel
import com.danieltifui.punga.ui.format.sizeText
import com.danieltifui.punga.ui.theme.PungaType
import java.time.LocalDate

@Composable
fun SettingsScreen(
    onOpenRules: () -> Unit,
    onOpenTags: () -> Unit,
    lockAvailable: Boolean,              // telefonul are amprentă, față sau PIN
    onEnableLock: () -> Unit,            // cere amprenta, apoi pornește blocarea
    modifier: Modifier = Modifier,
    aiViewModel: AiViewModel = hiltViewModel(),
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val colors = MaterialTheme.colorScheme
    val ai by aiViewModel.state.collectAsStateWithLifecycle()
    val theme by viewModel.themeMode.collectAsStateWithLifecycle()
    val gpu by viewModel.gpuEnabled.collectAsStateWithLifecycle()
    val dataMessage by viewModel.message.collectAsStateWithLifecycle()
    val lockEnabled by viewModel.lockEnabled.collectAsStateWithLifecycle()
    val statementCount by viewModel.statementCount.collectAsStateWithLifecycle()
    val reprocessing by viewModel.reprocessing.collectAsStateWithLifecycle()
    var confirmReprocess by remember { mutableStateOf(false) }
    var confirmDeleteModel by remember { mutableStateOf(false) }
    var confirmDeleteData by remember { mutableStateOf(false) }
    var restoreUri by remember { mutableStateOf<Uri?>(null) }      // fișierul ales, de confirmat

    val modelPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) aiViewModel.installModel(uri)
    }
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) viewModel.exportCsv(uri)
    }

    val backupPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.exportBackup(uri)
    }
    val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) restoreUri = uri
    }

    Column(modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
            Text("Setări", style = PungaType.titleLg)
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp)
        ) {
            // ---------- Model local ----------
            SectionTitle("Model local")
            SettingsCard {
                if (ai.modelInstalled) {
                    SettingsRow(
                        icon = Icons.Rounded.Memory, tint = colors.tertiary,
                        title = "Descărcat și pregătit",
                        subtitle = "Gemma 3n E4B · ${sizeText(ai.modelSizeBytes)} · rulează offline",
                        trailing = { Icon(Icons.Rounded.CheckCircle, null, tint = colors.tertiary) }
                    )
                } else {
                    SettingsRow(
                        icon = Icons.Rounded.Memory, tint = colors.onSurfaceVariant,
                        title = "Model neinstalat",
                        subtitle = "Alege fișierul .litertlm din Descărcări",
                        enabled = !ai.isBusy,
                        onClick = { modelPicker.launch(arrayOf("*/*")) },
                        trailing = { Icon(Icons.Rounded.ChevronRight, null, tint = colors.onSurfaceVariant) }
                    )
                }
                RowDivider()
                SettingsRow(
                    icon = Icons.Rounded.Speed, tint = colors.primary,
                    title = "Accelerare GPU",
                    subtitle = "Categorizare mai rapidă. Oprește-o dacă apar erori.",
                    onClick = { viewModel.setGpu(!gpu) },
                    trailing = { Switch(checked = gpu, onCheckedChange = null) }
                )
                if (ai.modelInstalled) {
                    RowDivider()
                    SettingsRow(
                        icon = Icons.Rounded.AutoAwesome, tint = colors.primary,
                        title = "Categorizează cu AI",
                        subtitle = "Pentru comercianții rămași fără categorie",
                        enabled = !ai.isBusy,
                        onClick = aiViewModel::categorizeUncategorized
                    )
                    RowDivider()
                    SettingsRow(
                        icon = Icons.Rounded.PlayArrow, tint = colors.primary,
                        title = "Testează modelul",
                        subtitle = "Rulează 4 comercianți de probă",
                        enabled = !ai.isBusy,
                        onClick = aiViewModel::runTest
                    )
                    RowDivider()
                    SettingsRow(
                        icon = Icons.Rounded.DeleteSweep, tint = colors.onSurfaceVariant,
                        title = "Șterge modelul",
                        subtitle = "Eliberează ${sizeText(ai.modelSizeBytes)}. Rămân doar regulile.",
                        enabled = !ai.isBusy,
                        onClick = { confirmDeleteModel = true }
                    )
                }
            }
            if (ai.isBusy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp))
            ai.message?.let {
                Text(it, style = PungaType.bodySm, color = colors.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
            }
            ai.testLines.forEach {
                Text(it, style = PungaType.bodySm, modifier = Modifier.padding(top = 4.dp, start = 4.dp))
            }

            // ---------- Categorii ----------
            SectionTitle("Categorii")
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.Tune, tint = colors.primary,
                    title = "Categorii și reguli",
                    subtitle = "Regulile tale, cele implicite și cele sugerate",
                    onClick = onOpenRules,
                    trailing = { Icon(Icons.Rounded.ChevronRight, null, tint = colors.onSurfaceVariant) }
                )
                RowDivider()
                SettingsRow(
                    icon = Icons.Rounded.Sell, tint = colors.primary,
                    title = "Etichete",
                    subtitle = "Cât ai cheltuit pe fiecare: vacanțe, proiecte, evenimente",
                    onClick = onOpenTags,
                    trailing = { Icon(Icons.Rounded.ChevronRight, null, tint = colors.onSurfaceVariant) }
                )
            }

            // ---------- Date ----------
            SectionTitle("Date")
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.Backup, tint = colors.primary,
                    title = "Salvează backup",
                    subtitle = "Tranzacții, reguli și setări, într-un fișier ales de tine",
                    onClick = { backupPicker.launch("punga-backup-${LocalDate.now()}.json") },
                    trailing = { Icon(Icons.Rounded.ChevronRight, null, tint = colors.onSurfaceVariant) }
                )
                RowDivider()
                SettingsRow(
                    icon = Icons.Rounded.Restore, tint = colors.primary,
                    title = "Restaurează din backup",
                    subtitle = "Înlocuiește datele actuale cu cele din fișier",
                    // Unele aplicații de fișiere nu recunosc .json, de aceea acceptăm și tipurile generice
                    onClick = { restorePicker.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) },
                    trailing = { Icon(Icons.Rounded.ChevronRight, null, tint = colors.onSurfaceVariant) }
                )
                RowDivider()
                SettingsRow(
                    icon = Icons.Rounded.Refresh, tint = colors.primary,
                    title = "Recitește extrasele",
                    subtitle = when {
                        reprocessing -> "Recitesc…"
                        statementCount == 0 -> "Niciun extras păstrat încă: se păstrează de la următorul import"
                        else -> "${monthsText(statementCount)} păstrate · aplică parserul actual"
                    },
                    enabled = statementCount > 0 && !reprocessing,
                    onClick = { confirmReprocess = true },
                    trailing = {
                        if (reprocessing) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Rounded.ChevronRight, null, tint = colors.onSurfaceVariant)
                    }
                )
                RowDivider()
                SettingsRow(
                    icon = Icons.Rounded.Download, tint = colors.primary,
                    title = "Exportă CSV",
                    subtitle = "Toate tranzacțiile, cu categorii",
                    onClick = { exportPicker.launch("punga-tranzactii.csv") },
                    trailing = { Icon(Icons.Rounded.ChevronRight, null, tint = colors.onSurfaceVariant) }
                )
                RowDivider()
                SettingsRow(
                    icon = Icons.Rounded.DeleteForever, tint = colors.error,
                    title = "Șterge toate datele",
                    titleColor = colors.error,
                    subtitle = "Tranzacții și reguli. Nu se poate anula.",
                    onClick = { confirmDeleteData = true }
                )
            }
            dataMessage?.let {
                Text(it, style = PungaType.bodySm, color = colors.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
            }

            // ---------- Aspect ----------
            // ---------- Securitate ----------
            SectionTitle("Securitate")
            SettingsCard {
                val toggle = { if (lockEnabled) viewModel.disableLock() else onEnableLock() }
                SettingsRow(
                    icon = Icons.Rounded.Fingerprint, tint = colors.primary,
                    title = "Blochează Pungă",
                    subtitle = when {
                        !lockAvailable && !lockEnabled -> "Setează întâi o amprentă sau un PIN în setările telefonului"
                        lockEnabled -> "Ceri amprenta la deschidere și după un minut în fundal"
                        else -> "Cu amprenta, fața sau PIN-ul telefonului"
                    },
                    enabled = lockAvailable || lockEnabled,
                    onClick = toggle,
                    trailing = {
                        Switch(
                            checked = lockEnabled,
                            onCheckedChange = { toggle() },
                            enabled = lockAvailable || lockEnabled
                        )
                    }
                )
            }

            SectionTitle("Aspect")
            SettingsCardPadded {
                Text("Temă", style = PungaType.body.copy(fontWeight = FontWeight.SemiBold))
                Spacer(Modifier.height(10.dp))
                val options = listOf(ThemeMode.SYSTEM to "Sistem", ThemeMode.LIGHT to "Deschisă", ThemeMode.DARK to "Închisă")
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    options.forEachIndexed { index, (mode, label) ->
                        SegmentedButton(
                            selected = theme == mode,
                            onClick = { viewModel.setTheme(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index, options.size),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = colors.primaryContainer,
                                activeContentColor = colors.onPrimaryContainer
                            )
                        ) { Text(label, style = PungaType.label) }
                    }
                }
            }

            // ---------- Încredere ----------
            Row(
                Modifier.fillMaxWidth().padding(top = 24.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(16.dp), tint = colors.primary)
                Spacer(Modifier.width(6.dp))
                Text("Pungă nu are cont, server sau reclame", style = PungaType.caption, color = colors.onSurfaceVariant)
            }
        }
    }

    if (confirmReprocess) {
        AlertDialog(
            onDismissRequest = { confirmReprocess = false },
            title = { Text("Recitești extrasele?") },
            text = {
                Text(
                    "Lunile cu extras păstrat se citesc din nou cu parserul de acum. " +
                            "Corecturile tale de categorie, notele și etichetele rămân. " +
                            "Fă un backup înainte, dacă vrei să poți reveni."
                )
            },
            confirmButton = { TextButton(onClick = { viewModel.reprocess(); confirmReprocess = false }) { Text("Recitește") } },
            dismissButton = { TextButton(onClick = { confirmReprocess = false }) { Text("Anulează") } }
        )
    }
    restoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { restoreUri = null },
            title = { Text("Restaurezi din backup?") },
            text = { Text("Toate tranzacțiile și regulile actuale se înlocuiesc cu cele din fișier. Modelul AI rămâne instalat.") },
            confirmButton = {
                TextButton(onClick = { viewModel.restoreBackup(uri); restoreUri = null }) { Text("Restaurează") }
            },
            dismissButton = { TextButton(onClick = { restoreUri = null }) { Text("Anulează") } }
        )
    }

    if (confirmDeleteModel) {
        AlertDialog(
            onDismissRequest = { confirmDeleteModel = false },
            title = { Text("Ștergi modelul?") },
            text = { Text("Categorizarea cu AI nu va mai merge până îl instalezi din nou. Regulile și tranzacțiile rămân.") },
            confirmButton = { TextButton(onClick = { aiViewModel.deleteModel(); confirmDeleteModel = false }) { Text("Șterge") } },
            dismissButton = { TextButton(onClick = { confirmDeleteModel = false }) { Text("Anulează") } }
        )
    }
    if (confirmDeleteData) {
        AlertDialog(
            onDismissRequest = { confirmDeleteData = false },
            title = { Text("Ștergi toate datele?") },
            text = { Text("Se șterg toate tranzacțiile și regulile tale. Modelul AI rămâne instalat. Nu se poate anula.") },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteAllData(); confirmDeleteData = false }) {
                    Text("Șterge tot", color = colors.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteData = false }) { Text("Anulează") } }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text, style = PungaType.label, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) { Column(content = content) }
}

@Composable
private fun SettingsCardPadded(content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) { Column(Modifier.padding(16.dp), content = content) }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(Modifier.padding(start = 68.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    titleColor: Color = Color.Unspecified,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier)
            .heightIn(min = 72.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.size(40.dp).background(colors.surfaceContainerHighest, MaterialTheme.shapes.medium),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, style = PungaType.body.copy(fontWeight = FontWeight.Bold), color = titleColor)
            Text(subtitle, style = PungaType.bodySm, color = colors.onSurfaceVariant)
        }
        trailing?.invoke()
    }
}

// „o lună” / „5 luni” / „20 de luni”
private fun monthsText(n: Int): String = when {
    n == 1 -> "o lună"
    n % 100 == 0 || n % 100 >= 20 -> "$n de luni"
    else -> "$n luni"
}
