package com.danieltifui.punga.data.ai

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

// Ține fișierul modelului în stocarea privată a aplicației; îl copiem o singură dată din Descărcări.
@Singleton
class ModelStore @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    val modelFile: File get() = File(context.filesDir, "model.litertlm")

    fun isInstalled(): Boolean = modelFile.exists() && modelFile.length() > 0

    suspend fun install(uri: Uri) = withContext(Dispatchers.IO) {
        // Copiem întâi într-un fișier temporar, ca o copiere întreruptă să nu lase un model stricat.
        val tmp = File(context.filesDir, "model.litertlm.tmp")
        val input = context.contentResolver.openInputStream(uri)
            ?: error("Nu pot deschide fișierul ales")
        input.use { source -> tmp.outputStream().use { source.copyTo(it) } }
        if (!tmp.renameTo(modelFile)) error("Nu am putut salva modelul")
    }

    fun sizeBytes(): Long = if (isInstalled()) modelFile.length() else 0L

    fun delete(): Boolean = modelFile.delete()
}