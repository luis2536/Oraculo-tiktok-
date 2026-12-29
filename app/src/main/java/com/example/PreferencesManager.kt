package com.example

import android.content.Context
import android.content.SharedPreferences
import com.example.core.AiProvider
import com.example.core.BotRule
import com.example.core.ConnectionMode
import com.example.core.LocalCognitiveEngine
import com.example.core.PersonaRole
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("oracle_prefs", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    var tiktokUser: String
        get() = prefs.getString("tiktok_user", "@username") ?: "@username"
        set(value) = prefs.edit().putString("tiktok_user", value).apply()

    var geminiApiKey: String
        get() = prefs.getString("gemini_api_key", "") ?: ""
        set(value) = prefs.edit().putString("gemini_api_key", value).apply()

    var systemPrompt: String
        get() = prefs.getString("system_prompt", PersonaRole.ORACLE.defaultSystemPrompt)
            ?: PersonaRole.ORACLE.defaultSystemPrompt
        set(value) = prefs.edit().putString("system_prompt", value).apply()

    var forceLocalAi: Boolean
        get() = prefs.getBoolean("force_local_ai", true)
        set(value) = prefs.edit().putBoolean("force_local_ai", value).apply()

    var ttsPitch: Float
        get() = prefs.getFloat("tts_pitch", 0.92f)
        set(value) = prefs.edit().putFloat("tts_pitch", value).apply()

    var ttsSpeed: Float
        get() = prefs.getFloat("tts_speed", 0.98f)
        set(value) = prefs.edit().putFloat("tts_speed", value).apply()

    var ttsEnabled: Boolean
        get() = prefs.getBoolean("tts_enabled", true)
        set(value) = prefs.edit().putBoolean("tts_enabled", value).apply()

    var isFullscreen: Boolean
        get() = prefs.getBoolean("is_fullscreen", false)
        set(value) = prefs.edit().putBoolean("is_fullscreen", value).apply()

    var isStreamMode: Boolean
        get() = prefs.getBoolean("is_stream_mode", false)
        set(value) = prefs.edit().putBoolean("is_stream_mode", value).apply()

    var geminiRpmLimit: Int
        get() = prefs.getInt("gemini_rpm_limit", 12)
        set(value) = prefs.edit().putInt("gemini_rpm_limit", value).apply()

    // Evolved multi-role, multi-connection & monetization preferences
    var activeRoleId: String
        get() = prefs.getString("active_role_id", PersonaRole.ORACLE.id) ?: PersonaRole.ORACLE.id
        set(value) = prefs.edit().putString("active_role_id", value).apply()

    var connectionModeId: String
        get() = prefs.getString("connection_mode_id", ConnectionMode.WEBVIEW_SCRAPER.id)
            ?: ConnectionMode.WEBVIEW_SCRAPER.id
        set(value) = prefs.edit().putString("connection_mode_id", value).apply()

    var wsBridgeUrl: String
        get() = prefs.getString("ws_bridge_url", "ws://127.0.0.1:8088/ws")
            ?: "ws://127.0.0.1:8088/ws"
        set(value) = prefs.edit().putString("ws_bridge_url", value).apply()

    var aiProviderId: String
        get() = prefs.getString("ai_provider_id", AiProvider.GEMINI.id) ?: AiProvider.GEMINI.id
        set(value) = prefs.edit().putString("ai_provider_id", value).apply()

    var customAiEndpoint: String
        get() = prefs.getString("custom_ai_endpoint", AiProvider.OPENAI_COMPATIBLE.defaultEndpoint)
            ?: AiProvider.OPENAI_COMPATIBLE.defaultEndpoint
        set(value) = prefs.edit().putString("custom_ai_endpoint", value).apply()

    var customAiModel: String
        get() = prefs.getString("custom_ai_model", AiProvider.GEMINI.defaultModel)
            ?: AiProvider.GEMINI.defaultModel
        set(value) = prefs.edit().putString("custom_ai_model", value).apply()

    var customAiKey: String
        get() = prefs.getString("custom_ai_key", "") ?: ""
        set(value) = prefs.edit().putString("custom_ai_key", value).apply()

    var autoCommandsEnabled: Boolean
        get() = prefs.getBoolean("auto_commands_enabled", true)
        set(value) = prefs.edit().putBoolean("auto_commands_enabled", value).apply()

    var offerTitle: String
        get() = prefs.getString("offer_title", "Lectura VIP + Carta 3D") ?: "Lectura VIP + Carta 3D"
        set(value) = prefs.edit().putString("offer_title", value).apply()

    var offerPrice: String
        get() = prefs.getString("offer_price", "30 Tokens / $5 USD") ?: "30 Tokens / $5 USD"
        set(value) = prefs.edit().putString("offer_price", value).apply()

    var offerGoalTokens: Int
        get() = prefs.getInt("offer_goal_tokens", 500)
        set(value) = prefs.edit().putInt("offer_goal_tokens", value).apply()

    fun loadBotRules(): List<BotRule> {
        val raw = prefs.getString("bot_rules_json", null) ?: return LocalCognitiveEngine.defaultBotRules
        return runCatching { json.decodeFromString<List<BotRule>>(raw) }
            .getOrDefault(LocalCognitiveEngine.defaultBotRules)
    }

    fun saveBotRules(rules: List<BotRule>) {
        val raw = runCatching { json.encodeToString(rules) }.getOrNull() ?: return
        prefs.edit().putString("bot_rules_json", raw).apply()
    }
}
