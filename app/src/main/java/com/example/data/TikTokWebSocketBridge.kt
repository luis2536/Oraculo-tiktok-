package com.example.data

import com.example.core.LiveEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit

/**
 * Universal WebSocket client compatible with:
 * - Included Rust Termux Engine (ws://127.0.0.1:8088/ws)
 * - TikFinity Desktop Bridge (ws://localhost:21213/)
 * - Custom tiktok-live-connector / EulerStream WebSocket relays
 */
class TikTokWebSocketBridge(
    private val scope: CoroutineScope,
    private val onEvent: (LiveEvent) -> Unit,
    private val onConnected: () -> Unit,
    private val onReconnecting: (String) -> Unit,
    private val onLatencyMs: (Long) -> Unit,
    private val onLog: (String) -> Unit
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(15, TimeUnit.SECONDS)
        .build()

    private var webSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var activeUrl: String = ""
    private var shouldStayConnected = false
    private var connectStartMs = 0L
    private var retryAttempt = 0

    fun connect(url: String) {
        disconnect()
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("ws://") && !cleanUrl.startsWith("wss://")) {
            onLog("Error WS: La URL debe iniciar con ws:// o wss://")
            onReconnecting("URL inválida")
            return
        }
        activeUrl = cleanUrl
        shouldStayConnected = true
        retryAttempt = 0
        openSocket()
    }

    private fun openSocket() {
        if (!shouldStayConnected) return
        connectStartMs = System.currentTimeMillis()
        onLog("Conectando WebSocket → $activeUrl")
        val request = Request.Builder().url(activeUrl).build()
        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                retryAttempt = 0
                val latency = (System.currentTimeMillis() - connectStartMs).coerceAtLeast(1L)
                onLatencyMs(latency)
                onLog("WS conectado (${latency}ms). Escuchando eventos en tiempo real.")
                onConnected()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                parseIncomingJson(text)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                onLog("WS cerrado ($code): $reason")
                if (shouldStayConnected) scheduleReconnect()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                onLog("Error WS: ${t.message ?: "conexión rechazada"}")
                if (shouldStayConnected) scheduleReconnect()
            }
        })
    }

    private fun scheduleReconnect() {
        reconnectJob?.cancel()
        retryAttempt = (retryAttempt + 1).coerceAtMost(5)
        val delayMs = (1500L * retryAttempt).coerceAtMost(10_000L)
        onReconnecting("Reintento #$retryAttempt en ${delayMs / 1000}s")
        reconnectJob = scope.launch(Dispatchers.IO) {
            delay(delayMs)
            if (shouldStayConnected) openSocket()
        }
    }

    fun disconnect() {
        shouldStayConnected = false
        reconnectJob?.cancel()
        reconnectJob = null
        webSocket?.close(1000, "Client disconnect")
        webSocket = null
    }

    private fun parseIncomingJson(raw: String) {
        runCatching {
            val root = json.parseToJsonElement(raw).jsonObject
            // Supports both {"type":"chat",...} (Rust engine) and {"event":"chat","data":{...}} (TikFinity)
            val eventType = (root.str("type") ?: root.str("event") ?: "").lowercase()
            val payload: JsonObject = root["data"]?.let {
                runCatching { it.jsonObject }.getOrNull()
            } ?: root

            val user = (payload.str("user")
                ?: payload.str("uniqueId")
                ?: payload.str("nickname")
                ?: payload.str("username")
                ?: "espectador")
                .removePrefix("@")

            when (eventType) {
                "chat", "comment" -> {
                    val msg = payload.str("text") ?: payload.str("comment") ?: payload.str("message") ?: return
                    if (msg.isNotBlank()) onEvent(LiveEvent.ChatComment(user, msg.trim(), "WS"))
                }
                "gift" -> {
                    val giftName = payload.str("giftName") ?: payload.str("gift") ?: "Regalo VIP"
                    val tokens = payload.int("tokens")
                        ?: payload.int("diamondCount")
                        ?: payload.int("coins")
                        ?: 1
                    onEvent(LiveEvent.GiftEvent(user, giftName, tokens.coerceAtLeast(1), "WS"))
                }
                "like" -> {
                    val count = payload.int("count") ?: payload.int("likeCount") ?: 1
                    onEvent(LiveEvent.LikeEvent(user, count.coerceAtLeast(1)))
                }
                "follow" -> onEvent(LiveEvent.FollowEvent(user))
                "share" -> onEvent(LiveEvent.ShareEvent(user))
                "roomuser", "viewers", "room_user" -> {
                    val count = payload.int("viewerCount") ?: payload.int("count") ?: return
                    onEvent(LiveEvent.ViewerCount(count))
                }
                "pong" -> {
                    val ts = payload.str("ts")?.toLongOrNull() ?: return
                    onLatencyMs((System.currentTimeMillis() - ts).coerceAtLeast(1L))
                }
            }
        }
    }

    private fun JsonObject.str(key: String): String? =
        runCatching { this[key]?.jsonPrimitive?.contentOrNull }.getOrNull()

    private fun JsonObject.int(key: String): Int? =
        runCatching { this[key]?.jsonPrimitive?.intOrNull }.getOrNull()
}
