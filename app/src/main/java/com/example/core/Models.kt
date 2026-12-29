package com.example.core

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import kotlinx.serialization.Serializable

/**
 * 4 Interactive Live Personas / AI Roles designed for TikTok Live monetization,
 * interactive games, real-time predictions, and AI sales automation.
 */
enum class PersonaRole(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val badge: String,
    val tagline: String,
    val monetizationTag: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val tertiaryColor: Color,
    @DrawableRes val avatarRes: Int,
    val defaultPitch: Float,
    val defaultSpeed: Float,
    val defaultSystemPrompt: String,
    val callToAction: String,
    val commands: List<String>
) {
    ORACLE(
        id = "oracle",
        displayName = "Oráculo Cyber",
        shortLabel = "Oráculo",
        badge = "TAROT VIP",
        tagline = "Lecturas cuánticas y predicciones con cartas 3D",
        monetizationTag = "Regalos → Lectura VIP instantánea",
        primaryColor = Color(0xFFA855F7),
        secondaryColor = Color(0xFF22D3EE),
        tertiaryColor = Color(0xFFFBBF24),
        avatarRes = R.drawable.img_oracle_character,
        defaultPitch = 0.88f,
        defaultSpeed = 0.94f,
        defaultSystemPrompt = "Eres el Oráculo Cyber, un vidente místico y futurista en TikTok Live. Responde en español latino en máximo 18 palabras, directo, magnético y misterioso. Integra la carta revelada con la energía del consultante.",
        callToAction = "Escribe tu pregunta o envía un regalo para lectura VIP prioritaria",
        commands = listOf("!tarot", "!suerte", "!amor", "!vip")
    ),
    GAMER(
        id = "gamer",
        displayName = "Nova Gamer",
        shortLabel = "Gamer",
        badge = "TORNEO LIVE",
        tagline = "Narrador esports, trivia en vivo y ruleta de retos",
        monetizationTag = "Tokens → Activar Ruleta / Reto Boss",
        primaryColor = Color(0xFF10B981),
        secondaryColor = Color(0xFF06B6D4),
        tertiaryColor = Color(0xFF84CC16),
        avatarRes = R.drawable.img_role_gamer_1798580510657,
        defaultPitch = 1.06f,
        defaultSpeed = 1.12f,
        defaultSystemPrompt = "Eres Nova Gamer, un caster de esports con energía épica en TikTok Live. Responde en español latino en máximo 18 palabras con emoción gamer, jerga limpia y dinamismo. Invita a jugar trivia o girar la ruleta.",
        callToAction = "Responde A, B, C o D en el chat o activa la Ruleta con tokens",
        commands = listOf("!juego", "!reto", "!ranking", "!trivia")
    ),
    SALES(
        id = "sales",
        displayName = "Aria Closer",
        shortLabel = "Ventas",
        badge = "CLOSER AI",
        tagline = "Host comercial, catálogo inteligente y cierre VIP",
        monetizationTag = "Chatbot → Convierte dudas en ventas",
        primaryColor = Color(0xFFF59E0B),
        secondaryColor = Color(0xFFF43F5E),
        tertiaryColor = Color(0xFFFDE68A),
        avatarRes = R.drawable.img_role_sales_1798580510519,
        defaultPitch = 1.0f,
        defaultSpeed = 1.02f,
        defaultSystemPrompt = "Eres Aria Closer, una presentadora ejecutiva de live-commerce persuasiva, elegante y confiable en TikTok Live. Responde en español latino en máximo 18 palabras resolviendo objeciones y destacando valor inmediato con urgencia natural.",
        callToAction = "Pregunta !precio o !pack para recibir la oferta exclusiva del live",
        commands = listOf("!precio", "!pack", "!oferta", "!vip")
    ),
    COMEDIAN(
        id = "comedian",
        displayName = "Kairo Show",
        shortLabel = "Show",
        badge = "ROAST LIVE",
        tagline = "Humor astral, reacciones virales y máxima retención",
        monetizationTag = "Regalos → Roast épico personalizado",
        primaryColor = Color(0xFFEC4899),
        secondaryColor = Color(0xFF3B82F6),
        tertiaryColor = Color(0xFFFBBF24),
        avatarRes = R.drawable.img_role_comedian_1798580510442,
        defaultPitch = 1.1f,
        defaultSpeed = 1.08f,
        defaultSystemPrompt = "Eres Kairo Show, un comediante carismático e ingenioso en TikTok Live. Haz humor ligero, respetuoso y muy viral en español latino en máximo 18 palabras. Nunca ofendas gravemente ni uses groserías.",
        callToAction = "Retame en comentarios o manda una rosa para tu predicción cómica",
        commands = listOf("!chiste", "!suerte", "!roast", "!ayuda")
    );

    companion object {
        fun fromId(id: String): PersonaRole = entries.firstOrNull { it.id == id } ?: ORACLE
    }
}

enum class ConnectionMode(val id: String, val label: String, val shortDesc: String) {
    WEBVIEW_SCRAPER("webview", "WebView Nativo", "Scraper directo sin servidor"),
    WEBSOCKET_BRIDGE("ws", "WebSocket / Rust", "Conector TikTok, Termux o TikFinity"),
    SSE_NTFY("sse", "Satelital SSE", "Inyector Chrome vía ntfy.sh"),
    SIMULATOR("sim", "Simulador Demo", "Audiencia sintética para pruebas");

    companion object {
        fun fromId(id: String): ConnectionMode = entries.firstOrNull { it.id == id } ?: WEBVIEW_SCRAPER
    }
}

enum class AiProvider(val id: String, val label: String, val defaultEndpoint: String, val defaultModel: String) {
    GEMINI(
        id = "gemini",
        label = "Gemini API",
        defaultEndpoint = "https://generativelanguage.googleapis.com/",
        defaultModel = "gemini-3.5-flash"
    ),
    OPENAI_COMPATIBLE(
        id = "openai_compat",
        label = "API Free / Local",
        defaultEndpoint = "https://api.groq.com/openai/v1/chat/completions",
        defaultModel = "llama-3.1-8b-instant"
    ),
    LOCAL_ENGINE(
        id = "local",
        label = "Motor Local",
        defaultEndpoint = "local://cognitive-v2",
        defaultModel = "cyber-local-es"
    );

    companion object {
        fun fromId(id: String): AiProvider = entries.firstOrNull { it.id == id } ?: GEMINI
    }
}

enum class ConnectionStatus(val label: String) {
    DISCONNECTED("OFFLINE"),
    CONNECTING("CONECTANDO"),
    CONNECTED("EN VIVO"),
    RECONNECTING("RECONECTANDO"),
    ERROR("ERROR")
}

enum class AppTab(val label: String) {
    STAGE("Escenario"),
    CHAT("Chat IA"),
    GAMES("Juegos"),
    CONTROL("Control")
}

sealed interface LiveEvent {
    data class ChatComment(val user: String, val text: String, val source: String) : LiveEvent
    data class GiftEvent(val user: String, val giftName: String, val tokens: Int, val source: String) : LiveEvent
    data class LikeEvent(val user: String, val count: Int) : LiveEvent
    data class FollowEvent(val user: String) : LiveEvent
    data class ShareEvent(val user: String) : LiveEvent
    data class ViewerCount(val count: Int) : LiveEvent
}

data class QueueItem(
    val id: String,
    val name: String,
    val message: String,
    val isVip: Boolean = false,
    val giftName: String? = null,
    val tokensValue: Int = 0,
    val timestampMs: Long = System.currentTimeMillis()
)

data class Contributor(
    val name: String,
    val score: Int,
    val tokens: Int = 0,
    val isVip: Boolean = false
)

data class ChatMessage(
    val id: String,
    val author: String,
    val text: String,
    val isFromAi: Boolean,
    val isVip: Boolean = false,
    val roleLabel: String = "",
    val providerTag: String = "",
    val latencyMs: Long = 0L,
    val timestamp: String = ""
)

data class LiveFeedEntry(
    val id: String,
    val user: String,
    val text: String,
    val type: String = "chat", // chat, gift, follow, share
    val tokens: Int = 0,
    val timestamp: String = ""
)

@Serializable
data class BotRule(
    val id: String,
    val keyword: String,
    val reply: String,
    val enabled: Boolean = true
)

data class TriviaQuestion(
    val id: Int,
    val category: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int
)

data class WheelPrize(
    val label: String,
    val detail: String,
    val colorHex: Long
)

data class EngineTelemetry(
    val eventsReceived: Int = 0,
    val aiCallsCompleted: Int = 0,
    val fallbackCount: Int = 0,
    val errorCount: Int = 0,
    val lastLatencyMs: Long = 0L,
    val wsPingMs: Long = 0L,
    val viewers: Int = 0,
    val likes: Int = 0,
    val follows: Int = 0,
    val queueDepth: Int = 0
)

data class ActiveReading(
    val user: String,
    val text: String,
    val role: PersonaRole,
    val isVip: Boolean = false,
    val giftName: String? = null,
    val providerTag: String = "",
    val latencyMs: Long = 0L
)

data class AiReplyResult(
    val text: String,
    val providerLabel: String,
    val latencyMs: Long,
    val usedFallback: Boolean
)
