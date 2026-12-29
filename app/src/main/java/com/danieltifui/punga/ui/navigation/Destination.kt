package com.danieltifui.punga.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

enum class Destination(
    val label: String,
    val icon: ImageVector,           // inactivă: contur
    val selectedIcon: ImageVector    // activă: plină
) {
    Home("Acasă", Icons.Outlined.Home, Icons.Rounded.Home),
    Transactions("Tranzacții", Icons.AutoMirrored.Outlined.ReceiptLong, Icons.AutoMirrored.Rounded.ReceiptLong),
    Comparison("Comparație", Icons.Outlined.BarChart, Icons.Rounded.BarChart),
    Salary("Salariu", Icons.Outlined.Savings, Icons.Rounded.Savings),
    Settings("Setări", Icons.Outlined.Settings, Icons.Rounded.Settings)
}

// Bara de jos: 80dp, fundal surface-raised, separator sus, indicator primary-container.
@Composable
fun PungaNavigationBar(selected: Destination, onSelect: (Destination) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column {
        HorizontalDivider(color = colors.outlineVariant)
        NavigationBar(containerColor = colors.surfaceContainerLowest, tonalElevation = androidx.compose.ui.unit.Dp.Hairline) {
            Destination.entries.forEach { destination ->
                val active = destination == selected
                NavigationBarItem(
                    selected = active,
                    onClick = { onSelect(destination) },
                    icon = {
                        Icon(
                            if (active) destination.selectedIcon else destination.icon,
                            contentDescription = null
                        )
                    },
                    label = { Text(destination.label) },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.onPrimaryContainer,
                        selectedTextColor = colors.onSurface,
                        indicatorColor = colors.primaryContainer,
                        unselectedIconColor = colors.onSurfaceVariant,
                        unselectedTextColor = colors.onSurfaceVariant
                    )
                )
            }
        }
    }
}