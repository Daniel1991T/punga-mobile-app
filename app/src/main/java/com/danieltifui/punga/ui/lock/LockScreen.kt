package com.danieltifui.punga.ui.lock

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.danieltifui.punga.R
import com.danieltifui.punga.ui.theme.PungaType

// Ce vezi cât Pungă e blocată: doar iconița și butonul. Nicio sumă.
@Composable
fun LockScreen(onUnlock: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    // Cerem deblocarea imediat ce apare ecranul; butonul rămâne dacă ai anulat
    LaunchedEffect(Unit) { onUnlock() }

    Surface(modifier.fillMaxSize(), color = colors.surface) {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painterResource(R.drawable.ic_launcher_foreground), contentDescription = null,
                modifier = Modifier.size(120.dp)
            )
            Text("Pungă e blocată", style = PungaType.titleLg)
            Text(
                "Deblochează cu amprenta, fața sau PIN-ul telefonului.",
                style = PungaType.body, color = colors.onSurfaceVariant, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, bottom = 32.dp)
            )
            Button(onClick = onUnlock, modifier = Modifier.height(56.dp)) {
                Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Deblochează", style = PungaType.titleMd)
            }
        }
    }
}
