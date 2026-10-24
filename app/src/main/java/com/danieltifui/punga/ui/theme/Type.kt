package com.danieltifui.punga.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.danieltifui.punga.R

// Manrope variabil: un singur fișier, greutăți diferite.
@OptIn(ExperimentalTextApi::class)
val Manrope = FontFamily(
    Font(R.font.manrope, FontWeight(500), variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.manrope, FontWeight(600), variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.manrope, FontWeight(700), variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.manrope, FontWeight(750), variationSettings = FontVariation.Settings(FontVariation.weight(750))),
    Font(R.font.manrope, FontWeight(800), variationSettings = FontVariation.Settings(FontVariation.weight(800)))
)

object PungaType {
    val amountDisplay = TextStyle(fontFamily = Manrope, fontWeight = FontWeight(800), fontSize = 40.sp, lineHeight = 44.sp, letterSpacing = (-0.8).sp, fontFeatureSettings = "tnum")
    val amountLg = TextStyle(fontFamily = Manrope, fontWeight = FontWeight(750), fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.4).sp, fontFeatureSettings = "tnum")
    val amountMd = TextStyle(fontFamily = Manrope, fontWeight = FontWeight(700), fontSize = 17.sp, lineHeight = 24.sp, letterSpacing = 0.sp, fontFeatureSettings = "tnum")
    val amountRow = TextStyle(fontFamily = Manrope, fontWeight = FontWeight(700), fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp, fontFeatureSettings = "tnum")
    val titleLg = TextStyle(fontFamily = Manrope, fontWeight = FontWeight(750), fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp)
    val titleMd = TextStyle(fontFamily = Manrope, fontWeight = FontWeight(700), fontSize = 17.sp, lineHeight = 24.sp, letterSpacing = 0.sp)
    val body = TextStyle(fontFamily = Manrope, fontWeight = FontWeight(500), fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.sp)
    val bodySm = TextStyle(fontFamily = Manrope, fontWeight = FontWeight(500), fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp)
    val label = TextStyle(fontFamily = Manrope, fontWeight = FontWeight(700), fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 0.1.sp)
    val caption = TextStyle(fontFamily = Manrope, fontWeight = FontWeight(600), fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp)
}

val PungaTypography = Typography(
    headlineSmall = PungaType.titleLg,
    titleMedium = PungaType.titleMd,
    bodyLarge = PungaType.body,
    bodyMedium = PungaType.bodySm,
    labelLarge = PungaType.label,
    labelSmall = PungaType.caption
)