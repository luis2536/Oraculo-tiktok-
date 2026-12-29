package com.example.data

import com.example.BuildConfig
import com.example.TarotCard
import com.example.core.AiProvider
import com.example.core.AiReplyResult
import com.example.core.LocalCognitiveEngine
import com.example.core.PersonaRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

@Serializable
private data class GeminiReq(
    val contents: List<GeminiContent>,
    val systemInstruction: GeminiContent? = null
)

@Serializable
private data class GeminiContent(
    val parts: List<GeminiPart>
)

@Serializable
private data class GeminiPart(
    val text: String? = null
)

@Serializable
private data class GeminiRes(
    val candidates: List<GeminiCandidate>? = null
)

@Serializable
private data class GeminiCandidate(
    val content: GeminiContent? = null
)

@Serializable
private data class OpenAiReq(
    val model: String,
    val messages: List<OpenAiMsg>,
    val max_tokens: Int = 90,
    val temperature: Double = 0.8
)

@Serializable
private data class OpenAiMsg(
    val role: String,
    val content: String
)

@Serializable
private data class OpenAiRes(
    val choices: List<OpenAiChoice>? = null
)

@Serializable
private data class OpenAiChoice(
    val message: OpenAiMsg? = null
)

/**
 * Multi-provider AI engine supporting:
 * - Gemini API (using BuildConfig.GEMINI_API_KEY or user-supplied key)
 * - OpenAI-Compatible free/local APIs (Groq Free, OpenRouter Free, Ollama Termux)
 * - Local-First Cognitive Engine (zero latency, offline resilient)
 */
class AiAgentService {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun generateReply(
        provider: AiProvider,
        role: PersonaRole,
        username: String,
        userPrompt: String,
        systemPrompt: String,
        card: TarotCard,
        isVip: Boolean,
        giftName: String?,
        offerTitle: String,
        offerPrice: String,
        geminiApiKey: String,
        customEndpoint: String,
        customModel: String,
        customApiKey: String
    ): AiReplyResult = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        val effectiveSystem = systemPrompt.ifBlank { role.defaultSystemPrompt }

        if (provider == AiProvider.LOCAL_ENGINE) {
            val text = LocalCognitiveEngine.generateLocalReply(
                role, username, userPrompt, card, isVip, giftName, offerTitle, offerPrice
            )
            return@withContext AiReplyResult(
                text = text,
                providerLabel = "Motor Local",
                latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L),
                usedFallback = false
            )
        }

        val cloudResult: Result<String> = when (provider) {
            AiProvider.GEMINI -> callGemini(
                apiKey = geminiApiKey.ifBlank { BuildConfig.GEMINI_API_KEY },
                model = customModel.ifBlank { AiProvider.GEMINI.defaultModel },
                systemPrompt = effectiveSystem,
                prompt = userPrompt
            )
            AiProvider.OPENAI_COMPATIBLE -> callOpenAiCompatible(
                endpoint = customEndpoint.ifBlank { AiProvider.OPENAI_COMPATIBLE.defaultEndpoint },
                model = customModel.ifBlank { AiProvider.OPENAI_COMPATIBLE.defaultModel },
                apiKey = customApiKey,
                systemPrompt = effectiveSystem,
                prompt = userPrompt
            )
            AiProvider.LOCAL_ENGINE -> Result.failure(IllegalStateException("local"))
        }

        val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
        cloudResult.fold(
            onSuccess = { reply ->
                AiReplyResult(
                    text = reply.trim().replace("\"", ""),
                    providerLabel = provider.label,
                    latencyMs = elapsed,
                    usedFallback = false
                )
            },
            onFailure = {
                // Resilient live fallback so the broadcast stream never goes silent
                val localText = LocalCognitiveEngine.generateLocalReply(
                    role, username, userPrompt, card, isVip, giftName, offerTitle, offerPrice
                )
                AiReplyResult(
                    text = localText,
                    providerLabel = "Local (Fallback)",
                    latencyMs = elapsed,
                    usedFallback = true
                )
            }
        )
    }

    private fun callGemini(
        apiKey: String,
        model: String,
        systemPrompt: String,
        prompt: String
    ): Result<String> = runCatching {
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            error("Gemini API Key no configurada")
        }
        val cleanModel = model.removePrefix("models/").trim().ifBlank { "gemini-2.5-flash" }
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent?key=$apiKey"
        val payload = GeminiReq(
            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt)))
        )
        val body = json.encodeToString(GeminiReq.serializer(), payload).toRequestBody(mediaType)
        val request = Request.Builder().url(url).post(body).build()
        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) error("HTTP ${response.code}")
            val parsed = json.decodeFromString(GeminiRes.serializer(), raw)
            parsed.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text?.takeIf { it.isNotBlank() }
                ?: error("Respuesta vacía de Gemini")
        }
    }

    private fun callOpenAiCompatible(
        endpoint: String,
        model: String,
        apiKey: String,
        systemPrompt: String,
        prompt: String
    ): Result<String> = runCatching {
        val trimmedUrl = endpoint.trim()
        if (!trimmedUrl.startsWith("http://") && !trimmedUrl.startsWith("https://")) {
            error("Endpoint inválido")
        }
        val payload = OpenAiReq(
            model = model.trim().ifBlank { "llama-3.1-8b-instant" },
            messages = listOf(
                OpenAiMsg("system", systemPrompt),
                OpenAiMsg("user", prompt)
            )
        )
        val body = json.encodeToString(OpenAiReq.serializer(), payload).toRequestBody(mediaType)
        val reqBuilder = Request.Builder().url(trimmedUrl).post(body)
        if (apiKey.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer ${apiKey.trim()}")
        }
        client.newCall(reqBuilder.build()).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) error("HTTP ${response.code}")
            val parsed = json.decodeFromString(OpenAiRes.serializer(), raw)
            parsed.choices?.firstOrNull()?.message?.content?.takeIf { it.isNotBlank() }
                ?: error("Respuesta vacía del endpoint")
        }
    }
}
