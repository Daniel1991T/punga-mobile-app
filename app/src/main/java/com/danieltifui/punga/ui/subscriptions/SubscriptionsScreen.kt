package com.danieltifui.punga.ui.subscriptions

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.danieltifui.punga.domain.summary.Subscription
import com.danieltifui.punga.ui.components.categoryIcon
import com.danieltifui.punga.ui.theme.LocalPunga
import com.danieltifui.punga.ui.theme.PungaType
import com.danieltifui.punga.ui.theme.categoryColor
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ro: Locale = Locale.forLanguageTag("ro-RO")

private fun paymentsText(n: Int): String = if (n == 1) "o plată recurentă" else "$n plăți recurente"

@Composable
fun SubscriptionsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SubscriptionsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    var toHide by remember { mutableStateOf<Subscription?>(null) }    // plata de confirmat
    BackHandler(onBack = onBack)

    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().height(64.dp).padding(start = 4.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Înapoi")
            }
            Text("Abonamente detectate", style = PungaType.titleLg)
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (state.items.isEmpty() && state.hidden.isEmpty()) {
                Text(
                    "Nu am găsit încă plăți recurente. Apar după ce ai importat cel puțin două luni.",
                    style = PungaType.body, color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 32.dp)
                )
                return@Column
            }

            // Total lunar estimat
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
                border = BorderStroke(1.dp, colors.outlineVariant)
            ) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                    Text("Total lunar estimat", style = PungaType.bodySm, color = colors.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(state.monthlyTotal.format(), style = PungaType.amountDisplay)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "lei", style = PungaType.amountMd, color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    Text(
                        "${paymentsText(state.items.size)} · ≈ ${state.yearlyTotal.format()} lei pe an",
                        style = PungaType.bodySm, color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }

            val flagged = state.items.count { it.higherThanUsual }
            if (flagged > 0) {
                WarningBanner {
                    Icon(Icons.Rounded.Flag, null, tint = LocalPunga.current.warning, modifier = Modifier.size(22.dp))
                    Column {
                        Text("$flagged de verificat", style = PungaType.body.copy(fontWeight = FontWeight.Bold))
                        Text(
                            if (flagged == 1) "O plată mai mare decât de obicei."
                            else "Plăți mai mari decât de obicei.",
                            style = PungaType.bodySm, color = colors.onSurfaceVariant
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
                border = BorderStroke(1.dp, colors.outlineVariant)
            ) {
                Column(Modifier.padding(start = 16.dp, end = 4.dp)) {
                    state.items.forEachIndexed { index, item ->
                        if (index > 0) HorizontalDivider(color = colors.outlineVariant)
                        SubscriptionRow(item, onHide = { toHide = item })
                    }
                }
            }

            // Cele ascunse de tine: se pot readuce oricând
            if (state.hidden.isNotEmpty()) {
                HiddenSubscriptions(state.hidden, onShow = viewModel::show)
            }

            Text(
                "Detectăm plățile care se repetă în luni diferite, cu sume apropiate. Estimarea poate greși: verifică-le în Tranzacții.",
                style = PungaType.caption, color = colors.onSurfaceVariant
            )
        }
    }

    // Confirmare înainte să scoatem plata din abonamente
    toHide?.let { item ->
        AlertDialog(
            onDismissRequest = { toHide = null },
            icon = { Icon(Icons.Rounded.EventBusy, null) },
            title = { Text("Nu e abonament?") },
            text = {
                Text(
                    "„${item.name}” nu mai apare în abonamente și nu mai intră în totalul lunar. " +
                            "Tranzacțiile rămân neschimbate, iar plata o poți readuce oricând din lista de jos."
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.hide(item); toHide = null }) { Text("Nu e abonament") }
            },
            dismissButton = { TextButton(onClick = { toHide = null }) { Text("Anulează") } }
        )
    }
}

@Composable
private fun SubscriptionRow(item: Subscription, onHide: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val tint = categoryColor(item.category ?: "Altele")
    val last = item.lastDate.format(DateTimeFormatter.ofPattern("d MMM", ro))
    val spoken = "${item.name}, ${item.amount.format()} lei, lunar, ultima pe $last" +
            if (item.higherThanUsual) ", mai mult decât de obicei" else ""

    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(vertical = 12.dp)
            .semantics(mergeDescendants = true) { contentDescription = spoken },
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.size(40.dp).background(tint.copy(alpha = 0.14f), MaterialTheme.shapes.medium),
            contentAlignment = Alignment.Center
        ) {
            Icon(categoryIcon(item.category ?: "Altele"), null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(item.name, style = PungaType.body.copy(fontWeight = FontWeight.Bold))
            Text("lunar · ultima pe $last", style = PungaType.bodySm, color = colors.onSurfaceVariant)
            if (item.higherThanUsual) {
                Spacer(Modifier.height(8.dp))
                WarningBanner(compact = true) {
                    Icon(Icons.Rounded.Warning, null, tint = LocalPunga.current.warning, modifier = Modifier.size(18.dp))
                    Text(
                        "Mai mult decât de obicei (${item.usualAmount.format()} lei)",
                        style = PungaType.bodySm
                    )
                }
            }
        }
        Text(item.amount.format(), style = PungaType.amountRow)
        // „Nu e abonament”: îl scoate din listă și din total
        IconButton(onClick = onHide, modifier = Modifier.offset(y = (-8).dp)) {
            Icon(Icons.Rounded.EventBusy, contentDescription = "Nu e abonament: ${item.name}", tint = colors.onSurfaceVariant)
        }
    }
}

// Lista plăților marcate „Nu e abonament”, restrânsă implicit
@Composable
private fun HiddenSubscriptions(items: List<Subscription>, onShow: (Subscription) -> Unit) {
    val colors = MaterialTheme.colorScheme
    var open by rememberSaveable { mutableStateOf(false) }
    Column {
        TextButton(onClick = { open = !open }) {
            Text(if (open) "Ascunde lista" else "Marcate „Nu e abonament” (${items.size})")
        }
        if (open) {
            items.forEach { item ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(item.name, style = PungaType.body)
                        Text("${item.amount.format()} lei", style = PungaType.bodySm, color = colors.onSurfaceVariant)
                    }
                    TextButton(onClick = { onShow(item) }) { Text("Arată din nou") }
                }
            }
        }
    }
}

@Composable
private fun WarningBanner(compact: Boolean = false, content: @Composable RowScope.() -> Unit) {
    val padding = if (compact) PaddingValues(horizontal = 10.dp, vertical = 8.dp) else PaddingValues(12.dp)
    Row(
        Modifier.fillMaxWidth()
            .background(LocalPunga.current.warning.copy(alpha = 0.14f), MaterialTheme.shapes.medium)
            .padding(padding),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}