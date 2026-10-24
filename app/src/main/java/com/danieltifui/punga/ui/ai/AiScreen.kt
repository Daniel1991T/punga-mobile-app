package com.danieltifui.punga.ui.ai

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun AiScreen(
    modifier: Modifier = Modifier,
    viewModel: AiViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.installModel(uri) }

    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            if (state.modelInstalled) "Model AI: instalat" else "Model AI: neinstalat",
            style = MaterialTheme.typography.titleMedium
        )

        Button(onClick = { picker.launch(arrayOf("*/*")) }, enabled = !state.isBusy) {
            Text("Alege fișierul modelului (.litertlm)")
        }

        Button(onClick = viewModel::runTest, enabled = state.modelInstalled && !state.isBusy) {
            Text("Testează modelul")
        }

        Button(onClick = viewModel::categorizeUncategorized, enabled = state.modelInstalled && !state.isBusy) {
            Text("Categorizează necategorizatele cu AI")
        }

        if (state.isBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.message?.let { Text(it) }
        state.testLines.forEach { Text(it) }
    }
}