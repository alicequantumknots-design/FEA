package com.example.data

import com.example.BuildConfig
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object GenerativeAIHelper {
    // The key is fetched from BuildConfig (Secrets Gradle Plugin)
    private val apiKey = BuildConfig.GEMINI_API_KEY

    private val model = GenerativeModel(
        modelName = "gemini-1.5-flash",
        apiKey = apiKey
    )

    suspend fun generateLegalDocument(prompt: String): String? = withContext(Dispatchers.IO) {
        try {
            val response = model.generateContent(
                content {
                    text("Actúa como un experto abogado mexicano especializado en derecho digital y forense. " +
                            "Genera un texto legal formal y detallado para un documento llamado: $prompt. " +
                            "El texto debe ser profesional, incluir cláusulas de integridad electrónica y " +
                            "mencionar el uso de la NOM-151.")
                }
            )
            response.text
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
