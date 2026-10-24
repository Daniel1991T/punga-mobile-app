package com.danieltifui.punga.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val PungaLight = lightColorScheme(
    primary = Color(0xFF0E5A52),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD3E8E1),
    onPrimaryContainer = Color(0xFF08332E),
    secondary = Color(0xFFA84A1B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF8E1D2),
    onSecondaryContainer = Color(0xFF6E2C0B),
    tertiary = Color(0xFF0B6A80),
    tertiaryContainer = Color(0xFFD4EBF0),
    onTertiaryContainer = Color(0xFF063D4A),
    error = Color(0xFFB3261E),
    errorContainer = Color(0xFFF9DEDB),
    onErrorContainer = Color(0xFF601410),
    background = Color(0xFFF5F0E6),
    onBackground = Color(0xFF1B2624),
    surface = Color(0xFFF5F0E6),
    onSurface = Color(0xFF1B2624),
    onSurfaceVariant = Color(0xFF56625E),
    surfaceContainerLowest = Color(0xFFFFFDF8),
    surfaceContainerHighest = Color(0xFFEBE4D6),
    surfaceContainerHigh = Color(0xFFFFFDF8),
    outline = Color(0xFF8C8577),
    outlineVariant = Color(0xFFE0D8C8),
    scrim = Color(16, 28, 26, alpha = 115)
)

val PungaDark = darkColorScheme(
    primary = Color(0xFF7CCFC0),
    onPrimary = Color(0xFF00342E),
    primaryContainer = Color(0xFF1D4A44),
    onPrimaryContainer = Color(0xFFC4ECE3),
    secondary = Color(0xFFF19B6C),
    onSecondary = Color(0xFF3B1503),
    secondaryContainer = Color(0xFF4A2412),
    onSecondaryContainer = Color(0xFFFFD9C4),
    tertiary = Color(0xFF72CFE4),
    tertiaryContainer = Color(0xFF123A44),
    onTertiaryContainer = Color(0xFFC6EEF7),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF5C1611),
    onErrorContainer = Color(0xFFFFDAD5),
    background = Color(0xFF0F1615),
    onBackground = Color(0xFFE8EEEB),
    surface = Color(0xFF0F1615),
    onSurface = Color(0xFFE8EEEB),
    onSurfaceVariant = Color(0xFFA2B0AB),
    surfaceContainerLowest = Color(0xFF172120),
    surfaceContainerHighest = Color(0xFF0A100F),
    surfaceContainerHigh = Color(0xFF1D2826),
    outline = Color(0xFF74827E),
    outlineVariant = Color(0xFF2A3634),
    scrim = Color(0, 0, 0, alpha = 158)
)

// Ce nu are rol în Material 3: avertismente și culorile categoriilor.
@Immutable
data class PungaExtra(
    val inkFaint: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val focusRing: Color,
    val cat01: Color, val cat02: Color, val cat03: Color, val cat04: Color, val cat05: Color,
    val cat06: Color, val cat07: Color, val cat08: Color, val cat09: Color, val cat10: Color,
    val catOther: Color
)

val PungaExtraLight = PungaExtra(
    inkFaint = Color(0xFF8B938F),
    warning = Color(0xFF8A5300),
    warningContainer = Color(0xFFFBE8C6),
    onWarningContainer = Color(0xFF573400),
    focusRing = Color(0xFF0E5A52),
    cat01 = Color(0xFF127A6E), cat02 = Color(0xFF3B5BB5), cat03 = Color(0xFF9A6A00),
    cat04 = Color(0xFF8A3F86), cat05 = Color(0xFFC0532A), cat06 = Color(0xFF4F6B80),
    cat07 = Color(0xFFB23A5A), cat08 = Color(0xFF5F701A), cat09 = Color(0xFF7D5638),
    cat10 = Color(0xFF1F7FA8), catOther = Color(0xFF857F76)
)

val PungaExtraDark = PungaExtra(
    inkFaint = Color(0xFF6D7A76),
    warning = Color(0xFFF2C062),
    warningContainer = Color(0xFF45300A),
    onWarningContainer = Color(0xFFFFE3AD),
    focusRing = Color(0xFF7CCFC0),
    cat01 = Color(0xFF5CC8B6), cat02 = Color(0xFF94ADF2), cat03 = Color(0xFFE8B84A),
    cat04 = Color(0xFFDC9BD7), cat05 = Color(0xFFF0936B), cat06 = Color(0xFFA3BCCF),
    cat07 = Color(0xFFF290AB), cat08 = Color(0xFFB9CC63), cat09 = Color(0xFFCFA682),
    cat10 = Color(0xFF6CC3E8), catOther = Color(0xFF8A9490)
)

val LocalPunga = staticCompositionLocalOf { PungaExtraLight }