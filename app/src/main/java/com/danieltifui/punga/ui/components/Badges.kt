package com.danieltifui.punga.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danieltifui.punga.ui.theme.PungaType

// Insigna „AI": apare pe tranzacțiile categorisite de model și neconfirmate de utilizator
@Composable
fun AiBadge(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier.height(18.dp)
            .background(colors.secondaryContainer, MaterialTheme.shapes.extraSmall)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(12.dp), tint = colors.onSecondaryContainer)
        Spacer(Modifier.width(3.dp))
        Text(
            "AI",
            style = PungaType.caption.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
            color = colors.onSecondaryContainer
        )
    }
}

// Eticheta de categorie: fundal neutru, punct în culoarea categoriei, textul mereu prezent
@Composable
fun CategoryTag(label: String, dot: Color, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier.background(colors.surfaceContainerHighest, MaterialTheme.shapes.extraSmall)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(8.dp).background(dot, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(label, style = PungaType.caption, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}