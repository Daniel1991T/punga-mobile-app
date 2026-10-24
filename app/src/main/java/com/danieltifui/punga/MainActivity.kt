package com.danieltifui.punga

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.danieltifui.punga.ui.ai.AiScreen
import com.danieltifui.punga.ui.home.HomeScreen
import com.danieltifui.punga.ui.navigation.Destination
import com.danieltifui.punga.ui.navigation.PungaNavigationBar
import com.danieltifui.punga.ui.rules.RulesScreen
import com.danieltifui.punga.ui.summary.SummaryScreen
import com.danieltifui.punga.ui.transactions.TransactionsScreen

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PungaTheme {
                var index by rememberSaveable { mutableIntStateOf(0) }
                var rulesOpen by rememberSaveable { mutableStateOf(false) }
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
                            onOpenTransactions = { index = Destination.Transactions.ordinal },
                            onOpenRules = { rulesOpen = true },
                            modifier = content
                        )
                        Destination.Transactions -> TransactionsScreen(content)
                        Destination.Comparison -> Box(content.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Comparația vine în curând.")
                        }
                        Destination.Settings -> AiScreen(content)
                    }
                }
            }
        }
    }
}