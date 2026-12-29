package com.example.ui.components

import android.annotation.SuppressLint
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TikTokScraperWebView(
    username: String,
    onComment: (String, String) -> Unit,
    onGift: (String, String, Int) -> Unit = { _, _, _ -> },
    onLog: (String) -> Unit
) {
    if (username.isBlank() || username == "@username") return

    val cleanUsername = if (username.startsWith("@")) username else "@$username"
    val url = "https://www.tiktok.com/$cleanUsername/live"

    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                // Use a standard desktop user agent to avoid mobile app redirects and force desktop layout where chat is easily parsable
                settings.userAgentString = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

                addJavascriptInterface(object {
                    @JavascriptInterface
                    fun sendComment(user: String, text: String) {
                        CoroutineScope(Dispatchers.Main).launch {
                            onComment(user, text)
                        }
                    }

                    @JavascriptInterface
                    fun sendGift(user: String, giftName: String, tokens: Int) {
                        CoroutineScope(Dispatchers.Main).launch {
                            onGift(user, giftName, tokens)
                        }
                    }
                    
                    @JavascriptInterface
                    fun sendLog(log: String) {
                        CoroutineScope(Dispatchers.Main).launch {
                            onLog(log)
                        }
                    }
                }, "TikTokBridge")

                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                        // Log JS errors for debugging
                        consoleMessage?.let {
                            if (it.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                                Log.e("TikTokScraper", "${it.message()} -- From line ${it.lineNumber()} of ${it.sourceId()}")
                            }
                        }
                        return super.onConsoleMessage(consoleMessage)
                    }
                }

                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        onLog("Página de TikTok Live cargada. Inyectando scraper JS con detector de Regalos y Tokens...")
                        
                        // Inject advanced, multi-selector robust JS observer with Gift & Token parser
                        val js = """
                            (function() {
                                TikTokBridge.sendLog("Iniciando observador de chat y regalos avanzado...");
                                var processedMessages = new Set();
                                
                                setInterval(function() {
                                    try {
                                        var chatMessages = [];
                                        
                                        // 1. Selector Fallback: data-e2e chat-message or gift-message
                                        var e2eList = document.querySelectorAll('[data-e2e="chat-message"], [data-e2e="gift-message"]');
                                        if (e2eList && e2eList.length > 0) {
                                            chatMessages = Array.from(e2eList);
                                        }
                                        
                                        // 2. Selector Fallback: Common TikTok webcast container classes
                                        if (chatMessages.length === 0) {
                                            var webcastList = document.querySelectorAll('div[class*="webcast-chatroom___item"], div[class*="ChatroomItem"], div[class*="ChatMessage"], div[class*="MessageContainer"], div[class*="webcast-chatroom___message"]');
                                            if (webcastList && webcastList.length > 0) {
                                                chatMessages = Array.from(webcastList);
                                            }
                                        }
                                        
                                        // 3. Selector Fallback: Inner elements inside ChatRoom
                                        if (chatMessages.length === 0) {
                                            var chatContainer = document.querySelector('[data-e2e="chat-room"], div[class*="ChatroomContainer"], div[class*="ChatRoom"]');
                                            if (chatContainer) {
                                                var pDivs = chatContainer.querySelectorAll('div');
                                                chatMessages = Array.from(pDivs).filter(function(el) {
                                                    return el.textContent.includes(':') || el.textContent.includes('envió') || el.textContent.includes('sent');
                                                });
                                            }
                                        }
                                        
                                        if (chatMessages && chatMessages.length > 0) {
                                            for (var i = 0; i < chatMessages.length; i++) {
                                                var msgNode = chatMessages[i];
                                                var user = "";
                                                var text = "";
                                                var raw = msgNode.innerText || msgNode.textContent || "";
                                                
                                                // Check for Gift patterns
                                                var isGift = false;
                                                var detectedGift = "Regalo Cósmico";
                                                var tokens = 1;
                                                
                                                if (raw.toLowerCase().includes("envió") || raw.toLowerCase().includes("sent") || raw.toLowerCase().includes("ha regalado") || raw.toLowerCase().includes("gift")) {
                                                    isGift = true;
                                                    if (raw.toLowerCase().includes("rosa") || raw.toLowerCase().includes("rose")) { detectedGift = "Rosa 🌹"; tokens = 1; }
                                                    else if (raw.toLowerCase().includes("corazón") || raw.toLowerCase().includes("heart")) { detectedGift = "Corazón ❤️"; tokens = 5; }
                                                    else if (raw.toLowerCase().includes("donut") || raw.toLowerCase().includes("dona")) { detectedGift = "Donut 🍩"; tokens = 30; }
                                                    else if (raw.toLowerCase().includes("pesas") || raw.toLowerCase().includes("weights")) { detectedGift = "Pesas 🏋️"; tokens = 10; }
                                                    else if (raw.toLowerCase().includes("galaxia") || raw.toLowerCase().includes("galaxy")) { detectedGift = "Galaxia 🌌"; tokens = 1000; }
                                                    else if (raw.toLowerCase().includes("diamante") || raw.toLowerCase().includes("diamond") || raw.toLowerCase().includes("león")) { detectedGift = "Diamante 💎"; tokens = 500; }
                                                }
                                                
                                                // Extraction Strategy A: data-e2e / classes
                                                var userNode = msgNode.querySelector('[data-e2e="comment-username"], span[class*="UserNickname"], span[class*="nickname"], span[class*="username"], a[href*="/@"]');
                                                var textNode = msgNode.querySelector('[data-e2e="comment-text"], [data-e2e="chat-message-text"], span[class*="CommentText"], span[class*="text"], span[class*="comment"]');
                                                
                                                if (userNode && textNode) {
                                                    user = userNode.innerText || userNode.textContent || "";
                                                    text = textNode.innerText || textNode.textContent || "";
                                                } else {
                                                    var spans = msgNode.querySelectorAll('span');
                                                    if (spans.length >= 2) {
                                                        user = spans[0].innerText || spans[0].textContent || "";
                                                        text = spans[spans.length - 1].innerText || spans[spans.length - 1].textContent || "";
                                                    } else {
                                                        var colonIdx = raw.indexOf(':');
                                                        if (colonIdx > 0) {
                                                            user = raw.substring(0, colonIdx);
                                                            text = raw.substring(colonIdx + 1);
                                                        } else {
                                                            user = raw.split(" ")[0];
                                                            text = raw;
                                                        }
                                                    }
                                                }
                                                
                                                user = user.replace(/[\s:@]/g, "").trim();
                                                text = text.trim();
                                                
                                                if (user && user.length >= 2) {
                                                    var msgKey = user + ":" + (isGift ? ("GIFT_" + detectedGift) : text);
                                                    if (!processedMessages.has(msgKey)) {
                                                        processedMessages.add(msgKey);
                                                        if (processedMessages.size > 500) processedMessages.clear();
                                                        
                                                        if (isGift) {
                                                            TikTokBridge.sendLog("🎁 REGALO DETECTADO -> @" + user + " envió " + detectedGift + " (" + tokens + " Tokens)");
                                                            TikTokBridge.sendGift(user, detectedGift, tokens);
                                                        } else if (text.length >= 3) {
                                                            TikTokBridge.sendLog("✔ COMENTARIO LEÍDO -> @" + user + ": " + text);
                                                            TikTokBridge.sendComment(user, text);
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } catch(e) {
                                        // Ignore transient DOM parsing errors
                                    }
                                }, 1000);
                            })();
                        """.trimIndent()
                        view?.evaluateJavascript(js, null)
                    }
                }
                loadUrl(url)
            }
        },
        update = { webView -> 
            if (webView.url != url && !webView.url.isNullOrEmpty()) {
                webView.loadUrl(url)
            }
        },
        modifier = Modifier.size(1.dp) // Hidden WebView
    )
}
