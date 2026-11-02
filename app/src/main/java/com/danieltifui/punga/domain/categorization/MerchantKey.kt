package com.danieltifui.punga.domain.categorization

// Numele comerciantului fără codurile care se schimbă de la o plată la alta.
// Păstrăm cuvintele până la primul care conține cifre:
//   „PDFE.COM* X6BD8L Sant Cugat”         → „pdfe.com”
//   „REELSHORT-394294587 SUNNYVALE USA”   → „reelshort”
//   „SPOTIFY P1234 Stockholm”             → „spotify”
//   „NTP*mavio BUCURESTI ROM”             → „ntp*mavio bucuresti rom” (fără cod, rămâne întreg)
fun merchantKey(merchant: String): String {
    val words = merchant.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    val kept = mutableListOf<String>()
    for (word in words) {
        val digit = word.indexOfFirst { it.isDigit() }
        if (digit == -1) {
            kept += word
            continue
        }
        // Cuvântul cu cod: păstrăm doar partea dinainte de cifre, dacă are sens („reelshort-”)
        val prefix = word.substring(0, digit).trimEnd { !it.isLetterOrDigit() }
        if (prefix.length >= 3) kept += prefix
        break
    }
    val key = kept.joinToString(" ").trimEnd { !it.isLetterOrDigit() }
    return key.ifEmpty { words.firstOrNull().orEmpty() }
}
