package com.danieltifui.punga.domain.categorization

// Modelul răspunde în text liber; acceptăm doar un nume exact din lista de categorii.
object CategoryAnswerParser {

    fun match(reply: String, categories: List<String>): String? {
        val cleaned = reply.trim().trim('"', '\'', '.', '«', '»', '„', '”').trim()
        if (cleaned.isEmpty()) return null

        categories.firstOrNull { it.equals(cleaned, ignoreCase = true) }?.let { return it }

        // Dacă a scris o propoziție, căutăm o categorie în ea (cele mai lungi întâi)
        return categories
            .sortedByDescending { it.length }
            .firstOrNull { cleaned.contains(it, ignoreCase = true) }
    }
}