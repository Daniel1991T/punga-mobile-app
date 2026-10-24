package com.danieltifui.punga

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TabRow
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import com.danieltifui.punga.ui.importing.ImportScreen
import com.danieltifui.punga.ui.theme.PungaTheme
import dagger.hilt.android.AndroidEntryPoint
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.danieltifui.punga.ui.ai.AiScreen
import com.danieltifui.punga.ui.summary.SummaryScreen

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PungaTheme {
                var tab by rememberSaveable { mutableIntStateOf(0) }
                Scaffold { innerPadding ->
                    Column(Modifier.padding(innerPadding)) {
                        TabRow(selectedTabIndex = tab) {
                            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Tranzacții") })
                            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Rezumat") })
                            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Model AI") })
                        }
                        when (tab) {
                            0 -> ImportScreen(Modifier.weight(1f))
                            1 -> SummaryScreen(Modifier.weight(1f))
                            else -> AiScreen(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}