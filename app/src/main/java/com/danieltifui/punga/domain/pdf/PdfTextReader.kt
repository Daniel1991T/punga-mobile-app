package com.danieltifui.punga.domain.pdf

import android.net.Uri

// Interfață: dacă schimbăm biblioteca PDF, restul aplicației nu se atinge.
interface PdfTextReader {
    suspend fun read(uri: Uri): String

    // Numărul de pagini; null dacă nu se poate afla
    suspend fun pageCount(uri: Uri): Int? = null
}