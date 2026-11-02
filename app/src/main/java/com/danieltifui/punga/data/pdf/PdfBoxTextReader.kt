package com.danieltifui.punga.data.pdf

import android.content.Context
import android.net.Uri
import com.danieltifui.punga.domain.pdf.PdfTextReader
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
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
                val stripper = ColumnAwareStripper()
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

private val DATE = Regex("""\d{2}/\d{2}/\d{4}""")
private val AMOUNT = Regex("""\d{1,3}(?:\.\d{3})*,\d{2}""")

// Pe pagina A4 a extrasului BRD: coloana Debit se termină spre x≈425, Credit spre x≈519.
private const val AMOUNT_ZONE_X = 380f     // sub această limită sunt cuvinte din descriere
private const val CREDIT_COLUMN_X = 470f   // peste, suma e în coloana Credit

// Pe rândurile care încep cu o dată, lipește la sumă coloana ei: „149,00~C” sau „149,00~D”.
// Restul textului rămâne neschimbat.
private class ColumnAwareStripper : PDFTextStripper() {
    private var atLineStart = true
    private var lineHasDate = false

    override fun writePageStart() {
        super.writePageStart()
        atLineStart = true
    }

    override fun writeLineSeparator() {
        super.writeLineSeparator()
        atLineStart = true
    }

    override fun writeString(text: String, textPositions: MutableList<TextPosition>) {
        val word = text.trim()
        if (atLineStart) {
            lineHasDate = DATE.matches(word)
            atLineStart = false
        }
        if (lineHasDate && textPositions.isNotEmpty() && AMOUNT.matches(word)) {
            val last = textPositions.last()
            val right = last.xDirAdj + last.widthDirAdj
            if (right > AMOUNT_ZONE_X) {
                val mark = if (right > CREDIT_COLUMN_X) "~C" else "~D"
                super.writeString(text + mark, textPositions)
                return
            }
        }
        super.writeString(text, textPositions)
    }
}