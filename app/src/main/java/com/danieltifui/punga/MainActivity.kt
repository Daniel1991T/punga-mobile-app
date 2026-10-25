package com.danieltifui.punga

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TabRow
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import com.danieltifui.punga.ui.importing.ImportScreen
import com.danieltifui.punga.ui.theme.PungaTheme
import dagger.hilt.android.AndroidEntryPoint
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.danieltifui.punga.data.settings.SettingsStore
import com.danieltifui.punga.data.settings.ThemeMode
import com.danieltifui.punga.ui.ai.AiScreen
import com.danieltifui.punga.ui.comparison.ComparisonScreen
import com.danieltifui.punga.ui.home.HomeScreen
import com.danieltifui.punga.ui.navigation.Destination
import com.danieltifui.punga.ui.navigation.PungaNavigationBar
import com.danieltifui.punga.ui.rules.RulesScreen
import com.danieltifui.punga.ui.settings.SettingsScreen
import com.danieltifui.punga.ui.summary.SummaryScreen
import com.danieltifui.punga.ui.transactions.TransactionsScreen
import jakarta.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var settings: SettingsStore
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeMode by settings.themeMode.collectAsStateWithLifecycle()
            val dark = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // Iconițele din bara de stare urmează tema aleasă, nu pe cea a sistemului
            SideEffect {
                val style = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            PungaTheme(dark = dark) {
                var index by rememberSaveable { mutableIntStateOf(0) }
                var rulesOpen by rememberSaveable { mutableStateOf(false) }
                var pendingCategory by rememberSaveable { mutableStateOf<String?>(null) }
                val destination = Destination.entries[index]

                Scaffold(
                    bottomBar = {
                        PungaNavigationBar(destination) {
                            index = it.ordinal
                            rulesOpen = false          // ieșim din Reguli când schimbi tabul
                        }
                    }
                ) { innerPadding ->
                    val content = Modifier.padding(innerPadding).statusBarsPadding()
                    if (rulesOpen) {
                        RulesScreen(onBack = { rulesOpen = false }, modifier = content)
                    } else when (destination) {
                        Destination.Home -> HomeScreen(
                            onOpenTransactions = { category ->
                                pendingCategory = category
                                index = Destination.Transactions.ordinal   // cum faci deja azi
                            },
                            onOpenRules = { rulesOpen = true }
                        )
                        Destination.Transactions -> TransactionsScreen(
                            initialCategory = pendingCategory,
                            onInitialCategoryConsumed = { pendingCategory = null }
                        )
                        Destination.Comparison -> ComparisonScreen(content)
                        Destination.Settings -> SettingsScreen(content)
                    }
                }
            }
        }
    }
}