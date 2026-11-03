package com.danieltifui.punga.ui.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danieltifui.punga.domain.categorization.DefaultCategoryRules
import com.danieltifui.punga.domain.model.CategorySource   // verifică pachetul
import com.danieltifui.punga.domain.model.Transaction
import com.danieltifui.punga.domain.model.TransactionType
import com.danieltifui.punga.domain.model.isCredit
import com.danieltifui.punga.ui.components.AiBadge
import com.danieltifui.punga.ui.components.CategoryTag
import com.danieltifui.punga.ui.components.categoryIcon
import com.danieltifui.punga.ui.format.transactionsText
import com.danieltifui.punga.ui.theme.PungaType
import com.danieltifui.punga.ui.theme.categoryColor
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ro: Locale = Locale.forLanguageTag("ro-RO")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionSheet(
    tx: Transaction,
    suggested: List<String>,          // categoriile cele mai folosite în lună
    sameMerchantCount: Int,           // câte tranzacții ar afecta regula
    onDismiss: () -> Unit,
    onConfirm: (category: String, applyToAll: Boolean, note: String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val income = tx.type == TransactionType.INCOME
    val current = tx.category ?: if (income) "Venit" else "Altele"
    val isAi = tx.categorySource == CategorySource.AI

    var selected by remember(tx.id) { mutableStateOf(current) }
    // Pornit implicit când corectezi un comerciant categorisit de AI
    var applyToAll by remember(tx.id) { mutableStateOf(isAi) }
    var showAll by remember(tx.id) { mutableStateOf(false) }
    var note by remember(tx.id) { mutableStateOf(tx.note.orEmpty()) }

    val allCategories = remember { DefaultCategoryRules.categories }   // vezi nota de după cod
    val shortList = remember(tx.id, suggested) { (listOf(current) + suggested).distinct().take(6) }
    val shown = if (showAll) allCategories else shortList
    val keyword = tx.merchant.trim().lowercase()
    val credit = tx.type.isCredit                       // încasare sau retur: suma cu „+”
    val amountText = if (credit) "+${tx.amount.format()}" else "\u2212${tx.amount.format()}"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceContainerHigh,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(width = 32.dp, height = 4.dp, color = colors.outline) }
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 12.dp)
                .navigationBarsPadding()
        ) {
            // Antet: avatar 48 + comerciant + dată
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val accent = if (income) colors.tertiary else categoryColor(current)
                Box(
                    Modifier.size(48.dp).background(colors.surfaceContainerHighest, MaterialTheme.shapes.medium),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(categoryIcon(current), null, tint = accent, modifier = Modifier.size(26.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(tx.merchant, style = PungaType.titleMd)
                    Text(
                        tx.date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", ro)).replaceFirstChar { it.uppercase() },
                        style = PungaType.bodySm, color = colors.onSurfaceVariant
                    )
                }
            }

            Row(Modifier.padding(top = 14.dp, bottom = 12.dp), verticalAlignment = Alignment.Bottom) {
                Text(amountText, style = PungaType.amountLg, color = if (credit) colors.tertiary else colors.onSurface)
                Spacer(Modifier.width(6.dp))
                Text("lei", style = PungaType.amountMd, color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 3.dp))
            }

            // Textul din extras. Păstrăm doar comerciantul curățat și numărul operațiunii.
            Text("Așa apare în extras", style = PungaType.caption, color = colors.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            val mono = PungaType.bodySm.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            Column(
                Modifier.fillMaxWidth()
                    .background(colors.surfaceContainerHighest, MaterialTheme.shapes.small)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(tx.merchant, style = mono)
                tx.operationId?.let { Text(it, style = mono, color = colors.onSurfaceVariant) }
            }

            // Nota ta: ce a fost, pentru cine, orice vrei să-ți amintești
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(NOTE_MAX_LENGTH) },
                label = { Text("Notă") },
                placeholder = { Text("de exemplu: cadou, garanție 2 ani") },
                maxLines = 3,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
            )

            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Categoria curentă", style = PungaType.bodySm, color = colors.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CategoryTag(current, if (income) colors.tertiary else categoryColor(current))
                    if (isAi) AiBadge()
                }
            }
            if (isAi) {
                Text(
                    "Propusă de modelul local. Confirmă sau schimbă.",
                    style = PungaType.caption, color = colors.onSurfaceVariant
                )
            }

            if (!income) {
                Text("Schimbă categoria", style = PungaType.titleMd.copy(fontSize = 15.sp), modifier = Modifier.padding(top = 14.dp, bottom = 10.dp))
                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        shown.forEach { name ->
                            val color = categoryColor(name)
                            val on = name == selected
                            FilterChip(
                                selected = on,
                                onClick = { selected = name },
                                label = { Text(name, style = PungaType.label) },
                                leadingIcon = {
                                    Icon(
                                        if (on) Icons.Rounded.Check else categoryIcon(name),
                                        null,
                                        Modifier.size(18.dp),
                                        tint = color
                                    )
                                },
                                shape = MaterialTheme.shapes.small,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color.Transparent,
                                    labelColor = colors.onSurface,
                                    selectedContainerColor = color.copy(alpha = 0.16f),
                                    selectedLabelColor = colors.onSurface
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = on,
                                    borderColor = colors.outline,
                                    selectedBorderColor = color
                                )
                            )
                        }
                        if (!showAll) {
                            FilterChip(
                                selected = false,
                                onClick = { showAll = true },
                                label = { Text("Toate", style = PungaType.label) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.MoreHoriz,
                                        null,
                                        Modifier.size(18.dp)
                                    )
                                },
                                shape = MaterialTheme.shapes.small,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = false,
                                    borderColor = colors.outline
                                )
                            )
                        }
                    }
                }
                // Regula pe comerciant: textul spune exact ce se salvează
                Row(
                    Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Aplică pentru toate tranzacțiile de la acest comerciant", style = PungaType.body.copy(fontWeight = FontWeight.Bold))
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (applyToAll) "Se salvează ca regulă: „$keyword” → $selected · afectează ${transactionsText(sameMerchantCount)}"
                            else "Se schimbă doar această tranzacție.",
                            style = PungaType.bodySm, color = colors.onSurfaceVariant
                        )
                    }
                    Switch(checked = applyToAll, onCheckedChange = { applyToAll = it })
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) { Text("Anulează") }
                // La încasări se salvează doar nota; la plăți, nota și categoria
                Button(onClick = { onConfirm(selected, applyToAll, note) }, modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Rounded.Check, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (income) "Salvează" else "Confirmă")
                }
            }
        }
    }
}

private const val NOTE_MAX_LENGTH = 200
