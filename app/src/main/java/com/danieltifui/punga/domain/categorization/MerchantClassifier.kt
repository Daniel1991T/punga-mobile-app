package com.danieltifui.punga.domain.categorization

// Clasifică comercianți necunoscuți. Implementarea (LiteRT-LM) e în spatele interfeței.
interface MerchantClassifier {
    // Returnează pentru fiecare comerciant categoria aleasă, sau null dacă răspunsul nu e valid.
    suspend fun classify(
        merchants: List<String>,
        categories: List<String>
    ): Map<String, String?>
}