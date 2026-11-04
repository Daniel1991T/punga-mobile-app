package com.danieltifui.punga.domain.model

const val TAG_MAX_LENGTH = 40

// Curăță ce scrie utilizatorul: fără spații în plus, fără goluri, fără dubluri
// („Vacanță  Grecia” și „vacanță grecia” sunt aceeași etichetă; o păstrăm pe prima).
fun cleanTagNames(names: List<String>): List<String> =
    names.map { it.trim().replace(Regex("\\s+"), " ").take(TAG_MAX_LENGTH) }
        .filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }
