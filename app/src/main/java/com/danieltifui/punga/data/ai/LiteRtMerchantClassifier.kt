package com.danieltifui.punga.data.ai

import android.content.Context
import com.danieltifui.punga.data.settings.SettingsStore
import com.danieltifui.punga.domain.categorization.CategoryAnswerParser
import com.danieltifui.punga.domain.categorization.MerchantClassifier
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class LiteRtMerchantClassifier @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val modelStore: ModelStore,
    private val settings: SettingsStore
) : MerchantClassifier {

    override suspend fun classify(
        merchants: List<String>,
        categories: List<String>
    ): Map<String, String?> = withContext(Dispatchers.IO) {
        val config = EngineConfig(
            modelPath = modelStore.modelFile.absolutePath,
            backend = if (settings.gpuEnabled.value) Backend.GPU() else Backend.CPU(),
            cacheDir = context.cacheDir.path   // accelerează încărcările următoare
        )
        val result = LinkedHashMap<String, String?>()

        // Motorul se deschide o dată pentru tot lotul și se închide la final (consumă multă memorie).
        Engine(config).use { engine ->
            engine.initialize()   // poate dura ~10 secunde
            val allowed = if (OTHER in categories) categories else categories + OTHER
            for (merchant in merchants) {
                // Conversație nouă pentru fiecare comerciant, ca să nu se adune context.
                val conversationConfig = ConversationConfig(
                    systemInstruction = Contents.of(SYSTEM_PROMPT),
                    samplerConfig = SamplerConfig(topK = 1, topP = 0.95, temperature = 0.1),
                    maxOutputToken = 24
                )
                engine.createConversation(conversationConfig).use { conversation ->
                    val reply = conversation.sendMessage(buildPrompt(merchant, allowed)).toString()
                    result[merchant] = CategoryAnswerParser.match(reply, allowed)
                }
            }
        }
        result
    }

    private fun buildPrompt(merchant: String, categories: List<String>): String =
        "Categorii: ${categories.joinToString("; ")}\nComerciant: $merchant\nCategorie:"

    companion object {
        private const val OTHER = "Altele"
        private const val SYSTEM_PROMPT =
            "Ești un asistent care încadrează plăți dintr-un extras de cont bancar românesc " +
                    "într-o categorie de cheltuieli. Răspunde cu exact UN nume de categorie din listă, " +
                    "copiat identic, fără alte cuvinte. Dacă nu ești sigur, răspunde Altele."
    }
}