package com.danieltifui.punga.domain.categorization

// Primul cuvânt din numele comerciantului: „PDFE.COM* X6BD8L Sant Cugat” → „pdfe.com”.
// Codul de după „*” diferă de la o plată la alta, de aceea nu comparăm tot numele.
fun merchantKey(merchant: String): String {
    val lower = merchant.trim().lowercase()
    return lower.split(' ', '*').firstOrNull { it.isNotBlank() } ?: lower
}
