package com.danieltifui.punga.data.pdf

import android.content.Context
import android.net.Uri
import com.danieltifui.punga.domain.pdf.PdfTextReader
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class PdfBoxTextReader @Inject constructor(
    @param:ApplicationContext private val context: Context
) : PdfTextReader {

    override suspend fun read(uri: Uri): String = withContext(Dispatchers.IO) {
        PDFBoxResourceLoader.init(context)
        val input = context.contentResolver.openInputStream(uri)
            ?: error("Nu pot deschide fișierul")
        input.use { stream ->
            PDDocument.load(stream).use { document ->
                val stripper = PDFTextStripper()
                // Ordinea corectă a textului în extrasele BRD
                stripper.sortByPosition = true
                stripper.getText(document)
            }
        }
    }

    override suspend fun pageCount(uri: Uri): Int? = withContext(Dispatchers.IO) {
        runCatching {
            PDFBoxResourceLoader.init(context)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                PDDocument.load(stream).use { it.numberOfPages }
            }
        }.getOrNull()
    }
}