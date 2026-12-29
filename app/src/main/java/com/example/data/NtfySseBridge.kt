package com.example.data

import com.example.core.LiveEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

/**
 * Streaming HTTP/SSE listener via ntfy.sh so users can relay live TikTok chat
 * straight from a desktop/mobile browser without running a local server.
 */
class NtfySseBridge(
    private val scope: CoroutineScope,
    private val onEvent: (LiveEvent) -> Unit,
    private val onConnected: () -> Unit,
    private val onError: (String) -> Unit,
    private val onLog: (String) -> Unit
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private var job: Job? = null

    fun connect(username: String) {
        disconnect()
        val clean = username.replace(Regex("[\\s:@]"), "").trim().ifBlank { "cyber_demo" }
        val url = "https://ntfy.sh/cyber_oraculo_${clean}/sse"
        onLog("Abriendo canal Satelital SSE → ntfy.sh/cyber_oraculo_$clean")

        job = scope.launch(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder().url(url).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) error("HTTP ${response.code}")
                    onConnected()
                    onLog("Satelital SSE conectado (@$clean). Esperando eventos.")
                    val stream = response.body?.byteStream() ?: error("Sin flujo SSE")
                    BufferedReader(InputStreamReader(stream)).use { reader ->
                        while (isActive) {
                            val line = reader.readLine() ?: break
                            if (line.startsWith("data:")) {
                                parseSseLine(line.removePrefix("data:").trim())
                            }
                        }
                    }
                }
            }.onFailure { err ->
                if (isActive) {
                    onLog("Error SSE: ${err.message}")
                    onError(err.message ?: "Error de conexión SSE")
                }
            }
        }
    }

    private fun parseSseLine(raw: String) {
        runCatching {
            val envelope = json.parseToJsonElement(raw).jsonObject
            val innerRaw = envelope["message"]?.jsonPrimitive?.contentOrNull ?: return
            val payload = json.parseToJsonElement(innerRaw).jsonObject
            val user = payload["user"]?.jsonPrimitive?.contentOrNull?.removePrefix("@") ?: "espectador"
            val gift = payload["gift"]?.jsonPrimitive?.contentOrNull
            val text = payload["text"]?.jsonPrimitive?.contentOrNull
            if (!gift.isNullOrBlank()) {
                val tokens = payload["tokens"]?.jsonPrimitive?.intOrNull ?: 1
                onEvent(LiveEvent.GiftEvent(user, gift, tokens, "SSE"))
            } else if (!text.isNullOrBlank()) {
                onEvent(LiveEvent.ChatComment(user, text.trim(), "SSE"))
            }
        }
    }

    fun disconnect() {
        job?.cancel()
        job = null
    }

    companion object {
        fun buildInjectorSnippet(username: String): String {
            val clean = username.replace(Regex("[\\s:@]"), "").trim().ifBlank { "usuario" }
            return "(function(){const t='cyber_oraculo_$clean';const s=new Set();console.log('%cCYBER BRIDGE ACTIVO → '+t,'color:#22d3ee;font-weight:bold');setInterval(()=>{document.querySelectorAll('[data-e2e=\"chat-message\"],div[class*=\"ChatroomItem\"]').forEach(n=>{const u=n.querySelector('[data-e2e=\"comment-username\"],span[class*=\"nickname\"]');const c=n.querySelector('[data-e2e=\"comment-text\"],span[class*=\"text\"]');const usr=u?u.innerText.replace(/[\\s:@]/g,''):'';const txt=c?c.innerText.trim():'';if(usr&&txt&&!s.has(usr+txt)){s.add(usr+txt);fetch('https://ntfy.sh/'+t,{method:'POST',body:JSON.stringify({user:usr,text:txt})});}});},2500);})();"
        }
    }
}
