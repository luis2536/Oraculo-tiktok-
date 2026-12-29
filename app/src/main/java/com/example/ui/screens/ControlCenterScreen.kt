package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.OracleViewModel
import com.example.core.AiProvider
import com.example.core.ConnectionMode
import com.example.core.ConnectionStatus
import com.example.data.NtfySseBridge
import com.example.ui.theme.*

@Composable
fun ControlCenterScreen(
    viewModel: OracleViewModel,
    modifier: Modifier = Modifier
) {
    val activeRole by viewModel.activeRole.collectAsState()
    val connMode by viewModel.connectionMode.collectAsState()
    val status by viewModel.connectionStatus.collectAsState()
    val tiktokUser by viewModel.tiktokUser.collectAsState()
    val wsUrl by viewModel.wsBridgeUrl.collectAsState()
    val aiProvider by viewModel.aiProvider.collectAsState()
    val geminiKey by viewModel.geminiApiKey.collectAsState()
    val customEndpoint by viewModel.customAiEndpoint.collectAsState()
    val customModel by viewModel.customAiModel.collectAsState()
    val customKey by viewModel.customAiKey.collectAsState()
    val systemPrompt by viewModel.systemPrompt.collectAsState()
    val rpmLimit by viewModel.rpmLimit.collectAsState()
    val autoCommands by viewModel.autoCommandsEnabled.collectAsState()
    val ttsEnabled by viewModel.ttsEnabled.collectAsState()
    val ttsPitch by viewModel.ttsPitch.collectAsState()
    val ttsSpeed by viewModel.ttsSpeed.collectAsState()
    val offerTitle by viewModel.offerTitle.collectAsState()
    val offerPrice by viewModel.offerPrice.collectAsState()
    val offerGoal by viewModel.offerGoalTokens.collectAsState()
    val botRules by viewModel.botRules.collectAsState()
    val telemetry by viewModel.telemetry.collectAsState()
    val logs by viewModel.connectionLogs.collectAsState()

    val clipboard = LocalClipboardManager.current
    var newRuleKey by remember { mutableStateOf("") }
    var newRuleReply by remember { mutableStateOf("") }
    var copiedMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Centro de Control Total",
            color = TextWhite,
            fontFamily = DisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp
        )

        // 1. Live Telemetry Matrix
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TelemetryTile("EVENTOS", "${telemetry.eventsReceived}", activeRole.secondaryColor, Modifier.weight(1f))
            TelemetryTile("IA CALLS", "${telemetry.aiCallsCompleted}", activeRole.primaryColor, Modifier.weight(1f))
            TelemetryTile("LATENCIA", "${telemetry.lastLatencyMs}ms", CyberGold, Modifier.weight(1f))
            TelemetryTile("COLA", "${telemetry.queueDepth}", StatusOnline, Modifier.weight(1f))
        }

        // 2. Conexiones TikTok Live (4 Modos)
        ControlSection("CONEXIÓN TIKTOK LIVE", Icons.Rounded.Hub, activeRole.secondaryColor) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ConnectionMode.entries.forEach { mode ->
                    FilterChip(
                        selected = mode == connMode,
                        onClick = { viewModel.setConnectionMode(mode) },
                        label = { Text(mode.label, fontSize = 11.sp) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("conn_mode_${mode.id}")
                    )
                }
            }
            Text(connMode.shortDesc, color = TextMuted, fontSize = 11.sp)

            if (connMode == ConnectionMode.WEBVIEW_SCRAPER || connMode == ConnectionMode.SSE_NTFY) {
                OutlinedTextField(
                    value = tiktokUser,
                    onValueChange = { viewModel.updateTiktokUser(it) },
                    label = { Text("Usuario TikTok Live") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (connMode == ConnectionMode.WEBSOCKET_BRIDGE) {
                OutlinedTextField(
                    value = wsUrl,
                    onValueChange = { viewModel.updateWsBridgeUrl(it) },
                    label = { Text("WebSocket URL (Rust / TikFinity / Relay)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssistChip(
                        onClick = { viewModel.updateWsBridgeUrl("ws://127.0.0.1:8088/ws") },
                        label = { Text("Rust Termux", fontSize = 10.sp) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    AssistChip(
                        onClick = { viewModel.updateWsBridgeUrl("ws://127.0.0.1:21213/") },
                        label = { Text("TikFinity", fontSize = 10.sp) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            if (connMode == ConnectionMode.SSE_NTFY) {
                OutlinedButton(
                    onClick = {
                        val snippet = NtfySseBridge.buildInjectorSnippet(tiktokUser)
                        clipboard.setText(AnnotatedString(snippet))
                        copiedMsg = "Script SSE copiado para consola de Chrome"
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copiar Script Inyector Chrome", fontSize = 12.sp)
                }
            }

            val isActive = status == ConnectionStatus.CONNECTED ||
                status == ConnectionStatus.CONNECTING ||
                status == ConnectionStatus.RECONNECTING
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { if (isActive) viewModel.disconnect() else viewModel.connect() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isActive) StatusOffline else StatusOnline,
                        contentColor = VoidBlack
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("connect_toggle_button")
                ) {
                    Icon(
                        if (isActive) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (isActive) "DESCONECTAR (${status.label})" else "CONECTAR AHORA",
                        fontFamily = DisplayFont,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 3. Motor de Inteligencia Artificial (Gemini / Free API / Motor Local)
        ControlSection("MOTOR DE IA & AGENTE", Icons.Rounded.Psychology, activeRole.primaryColor) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AiProvider.entries.forEach { prov ->
                    FilterChip(
                        selected = prov == aiProvider,
                        onClick = { viewModel.setAiProvider(prov) },
                        label = { Text(prov.label, fontSize = 11.sp) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ai_provider_${prov.id}")
                    )
                }
            }

            when (aiProvider) {
                AiProvider.GEMINI -> {
                    OutlinedTextField(
                        value = geminiKey,
                        onValueChange = { viewModel.updateGeminiApiKey(it) },
                        label = { Text("Gemini API Key (opcional si ya existe en BuildConfig)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customModel,
                        onValueChange = { viewModel.updateCustomAiModel(it) },
                        label = { Text("Modelo Gemini") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                AiProvider.OPENAI_COMPATIBLE -> {
                    OutlinedTextField(
                        value = customEndpoint,
                        onValueChange = { viewModel.updateCustomAiEndpoint(it) },
                        label = { Text("Endpoint (Groq / OpenRouter / Ollama)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customModel,
                        onValueChange = { viewModel.updateCustomAiModel(it) },
                        label = { Text("Modelo (ej: llama-3.1-8b-instant)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customKey,
                        onValueChange = { viewModel.updateCustomAiKey(it) },
                        label = { Text("API Key (vacío si usas Ollama local)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AssistChip(
                            onClick = {
                                viewModel.updateCustomAiEndpoint("https://api.groq.com/openai/v1/chat/completions")
                                viewModel.updateCustomAiModel("llama-3.1-8b-instant")
                            },
                            label = { Text("Groq Free", fontSize = 10.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        AssistChip(
                            onClick = {
                                viewModel.updateCustomAiEndpoint("http://127.0.0.1:11434/v1/chat/completions")
                                viewModel.updateCustomAiModel("llama3.2:3b")
                            },
                            label = { Text("Ollama Local", fontSize = 10.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                AiProvider.LOCAL_ENGINE -> {
                    Text(
                        "Modo local-first activo: respuestas instantáneas sin cuota API ni internet.",
                        color = StatusOnline,
                        fontSize = 11.5.sp
                    )
                }
            }

            OutlinedTextField(
                value = systemPrompt,
                onValueChange = { viewModel.updateSystemPrompt(it) },
                label = { Text("Personalidad del Rol (${activeRole.displayName})") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Límite RPM Anti-Bloqueo: $rpmLimit req/min", color = TextMuted, fontSize = 11.sp)
            Slider(
                value = rpmLimit.toFloat(),
                onValueChange = { viewModel.updateRpmLimit(it.toInt()) },
                valueRange = 2f..30f
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Comandos bot (!) y reglas FAQ", color = TextWhite, fontSize = 12.5.sp)
                Switch(checked = autoCommands, onCheckedChange = { viewModel.toggleAutoCommands(it) })
            }
        }

        // 4. Voz TTS & Síntesis en Tiempo Real
        ControlSection("VOZ NEURAL & TTS", Icons.Rounded.RecordVoiceOver, CyberGold) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Voz hablada en directo", color = TextWhite, fontSize = 13.sp)
                Switch(checked = ttsEnabled, onCheckedChange = { viewModel.toggleTts(it) })
            }
            Text("Tono: ${"%.2f".format(ttsPitch)}", color = TextMuted, fontSize = 11.sp)
            Slider(value = ttsPitch, onValueChange = { viewModel.updateTtsPitch(it) }, valueRange = 0.5f..1.6f)
            Text("Velocidad: ${"%.2f".format(ttsSpeed)}", color = TextMuted, fontSize = 11.sp)
            Slider(value = ttsSpeed, onValueChange = { viewModel.updateTtsSpeed(it) }, valueRange = 0.6f..1.5f)
            OutlinedButton(
                onClick = { viewModel.testVoice() },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("test_voice_button")
            ) {
                Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Probar Voz del Rol")
            }
        }

        // 5. Oferta de Monetización & Reglas Chatbot
        ControlSection("MONETIZACIÓN & CHATBOT FAQ", Icons.Rounded.MonetizationOn, StatusOnline) {
            OutlinedTextField(
                value = offerTitle,
                onValueChange = { viewModel.updateOffer(it, offerPrice, offerGoal) },
                label = { Text("Producto / Oferta VIP") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = offerPrice,
                    onValueChange = { viewModel.updateOffer(offerTitle, it, offerGoal) },
                    label = { Text("Precio") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = offerGoal.toString(),
                    onValueChange = { viewModel.updateOffer(offerTitle, offerPrice, it.toIntOrNull() ?: 500) },
                    label = { Text("Meta Tokens") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(vertical = 4.dp))
            Text("Reglas automáticas del Chatbot", color = TextWhite, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            botRules.forEach { rule ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfaceElevated)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Palabra: '${rule.keyword}'", color = CyberGold, fontFamily = MonoFont, fontSize = 10.sp)
                        Text(rule.reply, color = TextMuted, fontSize = 11.sp)
                    }
                    IconButton(onClick = { viewModel.removeBotRule(rule.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Eliminar regla", tint = StatusOffline, modifier = Modifier.size(18.dp))
                    }
                }
            }
            OutlinedTextField(
                value = newRuleKey,
                onValueChange = { newRuleKey = it },
                label = { Text("Palabra clave") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = newRuleReply,
                onValueChange = { newRuleReply = it },
                label = { Text("Respuesta automática") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    viewModel.addBotRule(newRuleKey, newRuleReply)
                    newRuleKey = ""
                    newRuleReply = ""
                },
                enabled = newRuleKey.isNotBlank() && newRuleReply.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Agregar Regla")
            }
        }

        // 6. Rust Termux Companion Crate Info
        ControlSection("MOTOR RUST (TERMUX / LOCAL-FIRST)", Icons.Rounded.Terminal, Color(0xFFFB923C)) {
            Text(
                text = "Se incluye un relay asíncrono real en Rust (/rust_engine) listo para Termux. Prioriza regalos VIP, deduplica eventos y retransmite por WebSocket a esta app.",
                color = TextMuted,
                fontSize = 11.5.sp
            )
            val rustCmd = "cd rust_engine && cargo run --release"
            Surface(
                color = VoidBlack,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(rustCmd, color = Color(0xFFFB923C), fontFamily = MonoFont, fontSize = 10.5.sp, modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(rustCmd))
                            copiedMsg = "Comando Rust copiado"
                        }
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar comando", tint = TextWhite, modifier = Modifier.size(18.dp))
                    }
                }
            }
            if (copiedMsg != null) {
                Text(copiedMsg!!, color = StatusOnline, fontSize = 11.sp)
            }
        }

        // 7. Consola de Logs en Tiempo Real
        ControlSection("CONSOLA DE TELEMETRÍA", Icons.Rounded.BugReport, TextMuted) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(VoidBlack)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    logs.take(25).forEach { line ->
                        Text(
                            text = line,
                            color = when {
                                line.contains("Error", true) -> StatusOffline
                                line.contains("VIP", true) -> CyberGold
                                else -> StatusOnline
                            },
                            fontFamily = MonoFont,
                            fontSize = 9.5.sp,
                            lineHeight = 13.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun TelemetryTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = color, fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(label, color = TextDim, fontFamily = MonoFont, fontSize = 8.5.sp)
        }
    }
}

@Composable
private fun ControlSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(title, color = accent, fontFamily = MonoFont, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 0.8.sp)
            }
            content()
        }
    }
}
