package com.example

import android.app.Application
import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ActiveReading
import com.example.core.AiProvider
import com.example.core.BotRule
import com.example.core.ChatMessage
import com.example.core.ConnectionMode
import com.example.core.ConnectionStatus
import com.example.core.Contributor
import com.example.core.EngineTelemetry
import com.example.core.LiveEvent
import com.example.core.LiveFeedEntry
import com.example.core.LocalCognitiveEngine
import com.example.core.PersonaRole
import com.example.core.QueueItem
import com.example.core.TarotDeck
import com.example.core.TriviaQuestion
import com.example.core.WheelPrize
import com.example.data.AiAgentService
import com.example.data.LiveSimulator
import com.example.data.NtfySseBridge
import com.example.data.TikTokWebSocketBridge
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// Preserved in com.example package for FlyingTarotCardDisplay compatibility
data class TarotCard(
    val id: String,
    val name: String,
    val imageUrl: String = "",
    val mainColorHex: String = "#A855F7",
    val secondaryColorHex: String = "#22D3EE",
    val runicSymbolName: String = "mystic",
    val meaning: String = "Misterio",
    val description: String = "Una carta revelada del vacío."
)

data class TriviaRoundState(
    val question: TriviaQuestion = LocalCognitiveEngine.triviaBank.first(),
    val votes: List<Int> = listOf(0, 0, 0, 0),
    val revealed: Boolean = false,
    val correctHits: Int = 0,
    val lastWinner: String? = null
)

class OracleViewModel(application: Application) : AndroidViewModel(application), TextToSpeech.OnInitListener {

    private val aiService = AiAgentService()
    private val prefs = PreferencesManager(application)
    private var tts: TextToSpeech? = null
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    // --- Role & Visual Mode ---
    private val _activeRole = MutableStateFlow(PersonaRole.fromId(prefs.activeRoleId))
    val activeRole: StateFlow<PersonaRole> = _activeRole.asStateFlow()

    private val _isFullscreen = MutableStateFlow(prefs.isFullscreen)
    val isFullscreen: StateFlow<Boolean> = _isFullscreen.asStateFlow()

    private val _isStreamMode = MutableStateFlow(prefs.isStreamMode)
    val isStreamMode: StateFlow<Boolean> = _isStreamMode.asStateFlow()

    // --- Connection Configuration & State ---
    private val _tiktokUser = MutableStateFlow(prefs.tiktokUser)
    val tiktokUser: StateFlow<String> = _tiktokUser.asStateFlow()

    private val _connectionMode = MutableStateFlow(ConnectionMode.fromId(prefs.connectionModeId))
    val connectionMode: StateFlow<ConnectionMode> = _connectionMode.asStateFlow()

    private val _wsBridgeUrl = MutableStateFlow(prefs.wsBridgeUrl)
    val wsBridgeUrl: StateFlow<String> = _wsBridgeUrl.asStateFlow()

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _errorFlow = MutableStateFlow<String?>(null)
    val errorFlow: StateFlow<String?> = _errorFlow.asStateFlow()

    // --- AI Configuration ---
    private val _aiProvider = MutableStateFlow(AiProvider.fromId(prefs.aiProviderId))
    val aiProvider: StateFlow<AiProvider> = _aiProvider.asStateFlow()

    private val _geminiApiKey = MutableStateFlow(prefs.geminiApiKey)
    val geminiApiKey: StateFlow<String> = _geminiApiKey.asStateFlow()

    private val _customAiEndpoint = MutableStateFlow(prefs.customAiEndpoint)
    val customAiEndpoint: StateFlow<String> = _customAiEndpoint.asStateFlow()

    private val _customAiModel = MutableStateFlow(prefs.customAiModel)
    val customAiModel: StateFlow<String> = _customAiModel.asStateFlow()

    private val _customAiKey = MutableStateFlow(prefs.customAiKey)
    val customAiKey: StateFlow<String> = _customAiKey.asStateFlow()

    private val _systemPrompt = MutableStateFlow(prefs.systemPrompt)
    val systemPrompt: StateFlow<String> = _systemPrompt.asStateFlow()

    private val _rpmLimit = MutableStateFlow(prefs.geminiRpmLimit)
    val rpmLimit: StateFlow<Int> = _rpmLimit.asStateFlow()

    private val _autoCommandsEnabled = MutableStateFlow(prefs.autoCommandsEnabled)
    val autoCommandsEnabled: StateFlow<Boolean> = _autoCommandsEnabled.asStateFlow()

    // --- Voice / TTS ---
    private val _ttsEnabled = MutableStateFlow(prefs.ttsEnabled)
    val ttsEnabled: StateFlow<Boolean> = _ttsEnabled.asStateFlow()

    private val _ttsPitch = MutableStateFlow(prefs.ttsPitch)
    val ttsPitch: StateFlow<Float> = _ttsPitch.asStateFlow()

    private val _ttsSpeed = MutableStateFlow(prefs.ttsSpeed)
    val ttsSpeed: StateFlow<Float> = _ttsSpeed.asStateFlow()

    private val _isOracleTalking = MutableStateFlow(false)
    val isOracleTalking: StateFlow<Boolean> = _isOracleTalking.asStateFlow()

    // --- Monetization & Offers ---
    private val _offerTitle = MutableStateFlow(prefs.offerTitle)
    val offerTitle: StateFlow<String> = _offerTitle.asStateFlow()

    private val _offerPrice = MutableStateFlow(prefs.offerPrice)
    val offerPrice: StateFlow<String> = _offerPrice.asStateFlow()

    private val _offerGoalTokens = MutableStateFlow(prefs.offerGoalTokens)
    val offerGoalTokens: StateFlow<Int> = _offerGoalTokens.asStateFlow()

    private val _totalTokensEarned = MutableStateFlow(0)
    val totalTokensEarned: StateFlow<Int> = _totalTokensEarned.asStateFlow()

    private val _totalGiftsReceived = MutableStateFlow(0)
    val totalGiftsReceived: StateFlow<Int> = _totalGiftsReceived.asStateFlow()

    private val _lastGiftEvent = MutableStateFlow<String?>(null)
    val lastGiftEvent: StateFlow<String?> = _lastGiftEvent.asStateFlow()

    private val _giftBurstNonce = MutableStateFlow(0)
    val giftBurstNonce: StateFlow<Int> = _giftBurstNonce.asStateFlow()

    // --- Live Data, Queue, Chat & Telemetry ---
    private val _connectionLogs = MutableStateFlow<List<String>>(emptyList())
    val connectionLogs: StateFlow<List<String>> = _connectionLogs.asStateFlow()

    private val _liveFeed = MutableStateFlow<List<LiveFeedEntry>>(emptyList())
    val liveFeed: StateFlow<List<LiveFeedEntry>> = _liveFeed.asStateFlow()

    private val _queue = MutableStateFlow<List<QueueItem>>(emptyList())
    val queue: StateFlow<List<QueueItem>> = _queue.asStateFlow()

    private val _contributors = MutableStateFlow<List<Contributor>>(emptyList())
    val contributors: StateFlow<List<Contributor>> = _contributors.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _activeReading = MutableStateFlow<ActiveReading?>(null)
    val activeReading: StateFlow<ActiveReading?> = _activeReading.asStateFlow()

    private val _isGeneratingAi = MutableStateFlow(false)
    val isGeneratingAi: StateFlow<Boolean> = _isGeneratingAi.asStateFlow()

    private val _currentTarotCard = MutableStateFlow<TarotCard?>(null)
    val currentTarotCard: StateFlow<TarotCard?> = _currentTarotCard.asStateFlow()

    private val _isTarotFlipped = MutableStateFlow(false)
    val isTarotFlipped: StateFlow<Boolean> = _isTarotFlipped.asStateFlow()

    private val _botRules = MutableStateFlow(prefs.loadBotRules())
    val botRules: StateFlow<List<BotRule>> = _botRules.asStateFlow()

    private val _telemetry = MutableStateFlow(EngineTelemetry())
    val telemetry: StateFlow<EngineTelemetry> = _telemetry.asStateFlow()

    // --- Interactive Games State ---
    private val _triviaState = MutableStateFlow(TriviaRoundState())
    val triviaState: StateFlow<TriviaRoundState> = _triviaState.asStateFlow()

    private val _lastWheelPrize = MutableStateFlow<WheelPrize?>(null)
    val lastWheelPrize: StateFlow<WheelPrize?> = _lastWheelPrize.asStateFlow()

    private val _yesNoResult = MutableStateFlow<Pair<String, String>?>(null)
    val yesNoResult: StateFlow<Pair<String, String>?> = _yesNoResult.asStateFlow()

    // --- Internal Bridges & Rate Limiting ---
    private val seenEventKeys = LinkedHashSet<String>()
    private var lastRequestTimeMs = 0L
    private var isProcessingQueue = false
    private var tarotSalt = 0
    private var triviaIndex = 0
    private val triviaVoters = mutableSetOf<String>()

    private val wsBridge = TikTokWebSocketBridge(
        scope = viewModelScope,
        onEvent = ::handleLiveEvent,
        onConnected = { _connectionStatus.value = ConnectionStatus.CONNECTED },
        onReconnecting = { msg ->
            _connectionStatus.value = ConnectionStatus.RECONNECTING
            addLog("WS: $msg")
        },
        onLatencyMs = { ping -> _telemetry.update { it.copy(wsPingMs = ping) } },
        onLog = ::addLog
    )

    private val sseBridge = NtfySseBridge(
        scope = viewModelScope,
        onEvent = ::handleLiveEvent,
        onConnected = { _connectionStatus.value = ConnectionStatus.CONNECTED },
        onError = { err ->
            _connectionStatus.value = ConnectionStatus.ERROR
            _errorFlow.value = "Error SSE: $err"
        },
        onLog = ::addLog
    )

    private val simulator = LiveSimulator(
        scope = viewModelScope,
        onEvent = ::handleLiveEvent,
        onLog = ::addLog
    )

    init {
        addLog("Núcleo Cyber-Oráculo v3.0 listo (Arquitectura Local-First).")
        addLog("Rol activo: ${_activeRole.value.displayName} • Proveedor IA: ${_aiProvider.value.label}")
        _chatMessages.value = listOf(
            ChatMessage(
                id = "welcome",
                author = _activeRole.value.displayName,
                text = "Sistema en línea. Elige un rol, conecta tu canal TikTok Live o pregúntame directamente aquí.",
                isFromAi = true,
                roleLabel = _activeRole.value.badge,
                providerTag = "Motor Local",
                timestamp = nowStr()
            )
        )
    }

    private fun nowStr(): String = timeFmt.format(Date())

    fun initTts(context: Context) {
        if (tts == null) {
            tts = TextToSpeech(context.applicationContext, this)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val esLa = Locale.forLanguageTag("es-MX")
            val result = tts?.setLanguage(esLa)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.language = Locale.forLanguageTag("es-ES")
            }
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isOracleTalking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isOracleTalking.value = false
                    viewModelScope.launch {
                        delay(1800)
                        if (!_isOracleTalking.value) {
                            _activeReading.value = null
                        }
                        isProcessingQueue = false
                        processNextInQueue()
                    }
                }

                override fun onError(utteranceId: String?) {
                    _isOracleTalking.value = false
                    isProcessingQueue = false
                    viewModelScope.launch { processNextInQueue() }
                }
            })
            addLog("Voz TTS neural inicializada (es-LA).")
        } else {
            addLog("Error inicializando motor TTS del dispositivo.")
        }
    }

    fun addLog(message: String) {
        val entry = "[${nowStr()}] $message"
        _connectionLogs.update { current ->
            val next = ArrayList<String>(current.size + 1)
            next.add(entry)
            next.addAll(current.take(99))
            next
        }
        Log.d("CyberOraculo", message)
    }

    // --- Role & Mode Switchers ---
    fun selectRole(role: PersonaRole) {
        if (_activeRole.value == role) return
        _activeRole.value = role
        prefs.activeRoleId = role.id
        _systemPrompt.value = role.defaultSystemPrompt
        prefs.systemPrompt = role.defaultSystemPrompt
        _ttsPitch.value = role.defaultPitch
        prefs.ttsPitch = role.defaultPitch
        _ttsSpeed.value = role.defaultSpeed
        prefs.ttsSpeed = role.defaultSpeed
        addLog("Persona cambiada → ${role.displayName} [${role.badge}]")
        appendChat(
            author = role.displayName,
            text = "${role.displayName} activo. ${role.callToAction}",
            isFromAi = true,
            providerTag = "Rol Activo"
        )
    }

    fun setConnectionMode(mode: ConnectionMode) {
        val wasActive = _connectionStatus.value == ConnectionStatus.CONNECTED ||
            _connectionStatus.value == ConnectionStatus.CONNECTING
        if (wasActive) disconnect()
        _connectionMode.value = mode
        prefs.connectionModeId = mode.id
        addLog("Modo de conexión: ${mode.label}")
    }

    fun setAiProvider(provider: AiProvider) {
        _aiProvider.value = provider
        prefs.aiProviderId = provider.id
        if (provider == AiProvider.GEMINI) {
            _customAiModel.value = AiProvider.GEMINI.defaultModel
            prefs.customAiModel = AiProvider.GEMINI.defaultModel
        } else if (provider == AiProvider.OPENAI_COMPATIBLE && _customAiModel.value.startsWith("gemini")) {
            _customAiModel.value = AiProvider.OPENAI_COMPATIBLE.defaultModel
            prefs.customAiModel = AiProvider.OPENAI_COMPATIBLE.defaultModel
        }
        addLog("Proveedor IA → ${provider.label}")
    }

    // --- Preference Setters ---
    fun updateTiktokUser(user: String) { _tiktokUser.value = user; prefs.tiktokUser = user }
    fun updateWsBridgeUrl(url: String) { _wsBridgeUrl.value = url; prefs.wsBridgeUrl = url }
    fun updateGeminiApiKey(key: String) { _geminiApiKey.value = key; prefs.geminiApiKey = key }
    fun updateCustomAiEndpoint(url: String) { _customAiEndpoint.value = url; prefs.customAiEndpoint = url }
    fun updateCustomAiModel(model: String) { _customAiModel.value = model; prefs.customAiModel = model }
    fun updateCustomAiKey(key: String) { _customAiKey.value = key; prefs.customAiKey = key }
    fun updateSystemPrompt(prompt: String) { _systemPrompt.value = prompt; prefs.systemPrompt = prompt }
    fun updateRpmLimit(limit: Int) { _rpmLimit.value = limit.coerceIn(1, 60); prefs.geminiRpmLimit = _rpmLimit.value }
    fun toggleAutoCommands(enabled: Boolean) { _autoCommandsEnabled.value = enabled; prefs.autoCommandsEnabled = enabled }
    fun toggleTts(enabled: Boolean) { _ttsEnabled.value = enabled; prefs.ttsEnabled = enabled; if (!enabled) stopSpeech() }
    fun updateTtsPitch(pitch: Float) { _ttsPitch.value = pitch; prefs.ttsPitch = pitch }
    fun updateTtsSpeed(speed: Float) { _ttsSpeed.value = speed; prefs.ttsSpeed = speed }
    fun toggleFullscreen(enabled: Boolean) { _isFullscreen.value = enabled; prefs.isFullscreen = enabled }
    fun toggleStreamMode(enabled: Boolean) { _isStreamMode.value = enabled; prefs.isStreamMode = enabled }
    fun updateOffer(title: String, price: String, goalTokens: Int) {
        _offerTitle.value = title; prefs.offerTitle = title
        _offerPrice.value = price; prefs.offerPrice = price
        val safeGoal = goalTokens.coerceAtLeast(10)
        _offerGoalTokens.value = safeGoal; prefs.offerGoalTokens = safeGoal
    }

    fun addBotRule(keyword: String, reply: String) {
        if (keyword.isBlank() || reply.isBlank()) return
        val next = _botRules.value + BotRule(UUID.randomUUID().toString(), keyword.trim(), reply.trim(), true)
        _botRules.value = next
        prefs.saveBotRules(next)
        addLog("Regla chatbot añadida: '$keyword'")
    }

    fun removeBotRule(id: String) {
        val next = _botRules.value.filterNot { it.id == id }
        _botRules.value = next
        prefs.saveBotRules(next)
    }

    fun toggleBotRule(id: String) {
        val next = _botRules.value.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
        _botRules.value = next
        prefs.saveBotRules(next)
    }

    // --- Connection Lifecycle ---
    fun connect() {
        val mode = _connectionMode.value
        _errorFlow.value = null
        when (mode) {
            ConnectionMode.WEBVIEW_SCRAPER -> {
                if (_tiktokUser.value.isBlank() || _tiktokUser.value == "@username") {
                    _errorFlow.value = "Ingresa tu usuario de TikTok en Control primero."
                    return
                }
                _connectionStatus.value = ConnectionStatus.CONNECTED
                addLog("WebView Scraper activo para ${_tiktokUser.value}")
            }
            ConnectionMode.WEBSOCKET_BRIDGE -> {
                _connectionStatus.value = ConnectionStatus.CONNECTING
                wsBridge.connect(_wsBridgeUrl.value)
            }
            ConnectionMode.SSE_NTFY -> {
                _connectionStatus.value = ConnectionStatus.CONNECTING
                sseBridge.connect(_tiktokUser.value)
            }
            ConnectionMode.SIMULATOR -> {
                _connectionStatus.value = ConnectionStatus.CONNECTED
                simulator.start()
            }
        }
    }

    fun disconnect() {
        wsBridge.disconnect()
        sseBridge.disconnect()
        simulator.stop()
        _connectionStatus.value = ConnectionStatus.DISCONNECTED
        addLog("Conexión detenida.")
    }

    // --- Event Ingestion (Rust-style bounded dedupe & VIP priority) ---
    fun handleLiveEvent(event: LiveEvent) {
        when (event) {
            is LiveEvent.ChatComment -> onNewCommentReceived(event.user, event.text, event.source)
            is LiveEvent.GiftEvent -> onGiftReceived(event.user, event.giftName, event.tokens)
            is LiveEvent.LikeEvent -> _telemetry.update { it.copy(likes = it.likes + event.count) }
            is LiveEvent.FollowEvent -> {
                _telemetry.update { it.copy(follows = it.follows + 1, eventsReceived = it.eventsReceived + 1) }
                appendLiveFeed(event.user, "¡Nuevo seguidor!", "follow")
            }
            is LiveEvent.ShareEvent -> {
                _telemetry.update { it.copy(eventsReceived = it.eventsReceived + 1) }
                appendLiveFeed(event.user, "Compartió el live", "share")
            }
            is LiveEvent.ViewerCount -> {
                _telemetry.update { it.copy(viewers = event.count) }
            }
        }
    }

    fun onNewCommentReceived(username: String, text: String, source: String = "LIVE") {
        val cleanUser = username.removePrefix("@").trim().ifBlank { "espectador" }
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return

        // Handle live Trivia vote (A, B, C, D) automatically
        val trimmedUpper = cleanText.uppercase()
        if (trimmedUpper in listOf("A", "B", "C", "D") && !_triviaState.value.revealed) {
            registerTriviaVote(cleanUser, trimmedUpper[0] - 'A')
            appendLiveFeed(cleanUser, "Votó: $trimmedUpper", "chat")
            return
        }

        if (cleanText.length < 2) return

        // Deduplicate recent identical events (bounded set of 250)
        val dedupeKey = "$cleanUser:$cleanText"
        if (!seenEventKeys.add(dedupeKey)) return
        if (seenEventKeys.size > 250) {
            seenEventKeys.iterator().let { it.next(); it.remove() }
        }

        _telemetry.update { it.copy(eventsReceived = it.eventsReceived + 1) }
        appendLiveFeed(cleanUser, cleanText, "chat")

        // Enqueue without blocking duplicate user spam
        val currentQueue = _queue.value
        if (currentQueue.none { it.name.equals(cleanUser, ignoreCase = true) }) {
            val item = QueueItem(
                id = UUID.randomUUID().toString(),
                name = cleanUser,
                message = cleanText,
                isVip = false
            )
            _queue.value = (currentQueue + item).take(30)
            updateQueueDepth()
        }
        processNextInQueue()
    }

    fun onGiftReceived(username: String, giftName: String, tokens: Int) {
        val cleanUser = username.removePrefix("@").trim().ifBlank { "vip_user" }
        val safeTokens = tokens.coerceAtLeast(1)

        _totalTokensEarned.update { it + safeTokens }
        _totalGiftsReceived.update { it + 1 }
        _lastGiftEvent.value = "@$cleanUser envió $giftName (+$safeTokens)"
        _giftBurstNonce.update { it + 1 }
        _telemetry.update { it.copy(eventsReceived = it.eventsReceived + 1) }

        appendLiveFeed(cleanUser, "$giftName (+$safeTokens Tokens)", "gift", safeTokens)
        addLog("REGALO VIP: @$cleanUser → $giftName (+$safeTokens)")
        updateLeaderboard(cleanUser, safeTokens * 10, safeTokens, isVip = true)

        val vipPrompt = "El espectador @$cleanUser acaba de regalar $giftName ($safeTokens tokens). Agradécele con carisma y dale una respuesta VIP especial acorde a tu rol."
        val vipItem = QueueItem(
            id = UUID.randomUUID().toString(),
            name = cleanUser,
            message = vipPrompt,
            isVip = true,
            giftName = giftName,
            tokensValue = safeTokens
        )
        // VIP jumps directly to front of queue
        _queue.update { q ->
            listOf(vipItem) + q.filterNot { it.name.equals(cleanUser, true) && !it.isVip }
        }
        updateQueueDepth()
        processNextInQueue()
    }

    private fun updateQueueDepth() {
        _telemetry.update { it.copy(queueDepth = _queue.value.size) }
    }

    private fun processNextInQueue() {
        if (isProcessingQueue || _isGeneratingAi.value || _isOracleTalking.value) return
        val next = _queue.value.firstOrNull() ?: return
        _queue.update { it.drop(1) }
        updateQueueDepth()
        isProcessingQueue = true
        executeAiTurn(
            username = next.name,
            message = next.message,
            isVip = next.isVip,
            giftName = next.giftName,
            fromDirectChat = false
        )
    }

    fun sendDirectChatMessage(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        appendChat(author = "Tú", text = clean, isFromAi = false)
        executeAiTurn(
            username = "Host",
            message = clean,
            isVip = false,
            giftName = null,
            fromDirectChat = true
        )
    }

    fun triggerSalesPitch() {
        val pitch = "Invita con energía al público a conocer '${_offerTitle.value}' por '${_offerPrice.value}' y explica el beneficio VIP en una frase corta."
        executeAiTurn("Live", pitch, isVip = true, giftName = "Oferta Destacada", fromDirectChat = false)
    }

    private fun executeAiTurn(
        username: String,
        message: String,
        isVip: Boolean,
        giftName: String?,
        fromDirectChat: Boolean
    ) {
        viewModelScope.launch {
            _isGeneratingAi.value = true
            try {
                val role = _activeRole.value
                tarotSalt++
                val card = TarotDeck.drawFor(username, tarotSalt)

                if (role == PersonaRole.ORACLE && !fromDirectChat) {
                    _currentTarotCard.value = card
                    _isTarotFlipped.value = true
                }

                // 1. Fast local bot commands & FAQ rules when enabled (zero API quota used!)
                if (_autoCommandsEnabled.value && !isVip) {
                    val cmdReply = LocalCognitiveEngine.handleCommand(
                        rawMessage = message,
                        username = username,
                        role = role,
                        offerTitle = _offerTitle.value,
                        offerPrice = _offerPrice.value,
                        topLeader = _contributors.value.firstOrNull()?.name,
                        card = card
                    )
                    if (cmdReply != null) {
                        presentReply(username, cmdReply, role, false, null, "Comando Bot", 2L, fromDirectChat)
                        return@launch
                    }

                    val faqRule = LocalCognitiveEngine.matchCustomRule(message, _botRules.value)
                    if (faqRule != null && !fromDirectChat) {
                        presentReply(username, "@$username ${faqRule.reply}", role, false, null, "Regla FAQ", 3L, false)
                        return@launch
                    }
                }

                // 2. Respect RPM limit for cloud AI calls
                if (_aiProvider.value != AiProvider.LOCAL_ENGINE && !fromDirectChat) {
                    val minInterval = (60_000L / _rpmLimit.value.coerceAtLeast(1))
                    val elapsed = System.currentTimeMillis() - lastRequestTimeMs
                    if (elapsed < minInterval) {
                        delay(minInterval - elapsed)
                    }
                }
                lastRequestTimeMs = System.currentTimeMillis()

                val contextualPrompt = if (role == PersonaRole.ORACLE) {
                    "Usuario: @$username. Carta revelada: ${card.name} (${card.meaning}). Mensaje: $message"
                } else {
                    "Usuario: @$username. Mensaje: $message"
                }

                val result = aiService.generateReply(
                    provider = _aiProvider.value,
                    role = role,
                    username = username,
                    userPrompt = contextualPrompt,
                    systemPrompt = _systemPrompt.value,
                    card = card,
                    isVip = isVip,
                    giftName = giftName,
                    offerTitle = _offerTitle.value,
                    offerPrice = _offerPrice.value,
                    geminiApiKey = _geminiApiKey.value,
                    customEndpoint = _customAiEndpoint.value,
                    customModel = _customAiModel.value,
                    customApiKey = _customAiKey.value
                )

                _telemetry.update {
                    it.copy(
                        aiCallsCompleted = it.aiCallsCompleted + 1,
                        fallbackCount = it.fallbackCount + if (result.usedFallback) 1 else 0,
                        lastLatencyMs = result.latencyMs
                    )
                }

                if (!fromDirectChat) {
                    updateLeaderboard(username, if (isVip) 50 else 10, 0, isVip)
                }
                presentReply(
                    username = username,
                    text = result.text,
                    role = role,
                    isVip = isVip,
                    giftName = giftName,
                    providerTag = result.providerLabel,
                    latencyMs = result.latencyMs,
                    fromDirectChat = fromDirectChat
                )
            } catch (e: Exception) {
                _telemetry.update { it.copy(errorCount = it.errorCount + 1) }
                addLog("Error procesando turno IA: ${e.message}")
                isProcessingQueue = false
            } finally {
                _isGeneratingAi.value = false
            }
        }
    }

    private fun presentReply(
        username: String,
        text: String,
        role: PersonaRole,
        isVip: Boolean,
        giftName: String?,
        providerTag: String,
        latencyMs: Long,
        fromDirectChat: Boolean
    ) {
        val reading = ActiveReading(username, text, role, isVip, giftName, providerTag, latencyMs)
        _activeReading.value = reading
        appendChat(
            author = role.displayName,
            text = text,
            isFromAi = true,
            isVip = isVip,
            providerTag = providerTag,
            latencyMs = latencyMs
        )
        if (_ttsEnabled.value && tts != null) {
            speakText(text)
        } else {
            viewModelScope.launch {
                delay(if (fromDirectChat) 3200 else 4500)
                if (!_isOracleTalking.value) _activeReading.value = null
                isProcessingQueue = false
                processNextInQueue()
            }
        }
    }

    fun speakText(text: String) {
        if (!_ttsEnabled.value) return
        tts?.setPitch(_ttsPitch.value)
        tts?.setSpeechRate(_ttsSpeed.value)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "CyberSpeech_${System.currentTimeMillis()}")
    }

    fun testVoice() {
        val role = _activeRole.value
        val sample = "Hola, soy ${role.displayName}. Mi sistema de voz y escenario 3D está listo para el directo."
        _activeReading.value = ActiveReading("Prueba", sample, role, providerTag = "TTS")
        speakText(sample)
    }

    fun stopSpeech() {
        tts?.stop()
        _isOracleTalking.value = false
        isProcessingQueue = false
        _activeReading.value = null
    }

    fun manualAsk(username: String, question: String) {
        onNewCommentReceived(username.ifBlank { "Invitado" }, question, "MANUAL")
    }

    fun simulateVipGift(username: String, giftName: String, tokens: Int) {
        onGiftReceived(username.ifBlank { "Invitado" }, giftName, tokens)
    }

    fun dismissTarotCard() {
        _isTarotFlipped.value = false
        viewModelScope.launch {
            delay(350)
            _currentTarotCard.value = null
        }
    }

    fun drawRandomTarotCard() {
        tarotSalt++
        val card = TarotDeck.drawFor(_activeRole.value.id + System.currentTimeMillis(), tarotSalt)
        _currentTarotCard.value = card
        _isTarotFlipped.value = true
        val line = "Carta revelada: ${card.name}. ${card.meaning}. ${card.description}"
        _activeReading.value = ActiveReading("Tarot 3D", line, _activeRole.value, providerTag = "Mazo")
        speakText(line)
    }

    // --- Interactive Games ---
    private fun registerTriviaVote(user: String, optionIdx: Int) {
        if (optionIdx !in 0..3 || !triviaVoters.add(user.lowercase())) return
        _triviaState.update { state ->
            val updatedVotes = state.votes.toMutableList()
            updatedVotes[optionIdx] = updatedVotes[optionIdx] + 1
            val isRight = optionIdx == state.question.correctIndex
            state.copy(
                votes = updatedVotes,
                correctHits = state.correctHits + if (isRight) 1 else 0,
                lastWinner = if (isRight) user else state.lastWinner
            )
        }
        if (optionIdx == _triviaState.value.question.correctIndex) {
            updateLeaderboard(user, 25, 0, false)
        }
    }

    fun revealTriviaAnswer() {
        val current = _triviaState.value
        _triviaState.value = current.copy(revealed = true)
        val correctLetter = listOf("A", "B", "C", "D")[current.question.correctIndex]
        val answer = current.question.options[current.question.correctIndex]
        val winner = current.lastWinner?.let { " ¡Punto para @$it!" } ?: ""
        speakText("Respuesta correcta: $correctLetter, $answer.$winner")
    }

    fun nextTriviaQuestion() {
        triviaIndex = (triviaIndex + 1) % LocalCognitiveEngine.triviaBank.size
        triviaVoters.clear()
        val q = LocalCognitiveEngine.triviaBank[triviaIndex]
        _triviaState.value = TriviaRoundState(question = q)
        speakText("Nueva trivia: ${q.question}")
    }

    fun onWheelSpinFinished(prize: WheelPrize) {
        _lastWheelPrize.value = prize
        addLog("RULETA: Premio → ${prize.label}")
        _giftBurstNonce.update { it + 1 }
        val text = "¡La ruleta cayó en ${prize.label}! ${prize.detail}"
        _activeReading.value = ActiveReading("Ruleta", text, _activeRole.value, isVip = true, providerTag = "Juego")
        speakText(text)
    }

    fun askYesNoOracle(question: String) {
        val result = LocalCognitiveEngine.generateYesNoPrediction(question)
        _yesNoResult.value = result
        speakText("${result.first}. ${result.second}")
    }

    private fun updateLeaderboard(user: String, points: Int, tokens: Int, isVip: Boolean) {
        _contributors.update { list ->
            val existing = list.firstOrNull { it.name.equals(user, true) }
            val nextScore = (existing?.score ?: 0) + points
            val nextTokens = (existing?.tokens ?: 0) + tokens
            (list.filterNot { it.name.equals(user, true) } +
                Contributor(user, nextScore, nextTokens, isVip || (existing?.isVip == true)))
                .sortedByDescending { it.score }
                .take(10)
        }
    }

    private fun appendLiveFeed(user: String, text: String, type: String, tokens: Int = 0) {
        val entry = LiveFeedEntry(
            id = UUID.randomUUID().toString(),
            user = user,
            text = text,
            type = type,
            tokens = tokens,
            timestamp = nowStr()
        )
        _liveFeed.update { listOf(entry) + it.take(49) }
    }

    private fun appendChat(
        author: String,
        text: String,
        isFromAi: Boolean,
        isVip: Boolean = false,
        providerTag: String = "",
        latencyMs: Long = 0L
    ) {
        val msg = ChatMessage(
            id = UUID.randomUUID().toString(),
            author = author,
            text = text,
            isFromAi = isFromAi,
            isVip = isVip,
            roleLabel = if (isFromAi) _activeRole.value.badge else "",
            providerTag = providerTag,
            latencyMs = latencyMs,
            timestamp = nowStr()
        )
        _chatMessages.update { (it + msg).takeLast(60) }
    }

    fun clearError() { _errorFlow.value = null }

    fun clearChat() {
        _chatMessages.value = emptyList()
        addLog("Historial de chat limpiado.")
    }

    override fun onCleared() {
        super.onCleared()
        tts?.stop()
        tts?.shutdown()
        disconnect()
    }
}
