package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.OracleViewModel
import com.example.core.ChatMessage
import com.example.ui.theme.*

@Composable
fun ChatAgentScreen(
    viewModel: OracleViewModel,
    modifier: Modifier = Modifier
) {
    val activeRole by viewModel.activeRole.collectAsState()
    val messages by viewModel.chatMessages.collectAsState()
    val liveFeed by viewModel.liveFeed.collectAsState()
    val queue by viewModel.queue.collectAsState()
    val isGenerating by viewModel.isGeneratingAi.collectAsState()
    val aiProvider by viewModel.aiProvider.collectAsState()

    var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = Chat IA, 1 = Live Feed & Cola
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty() && selectedSubTab == 0) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        // Header + Sub-tab Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Agente & Chatbot IA",
                    color = TextWhite,
                    fontFamily = DisplayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                Text(
                    text = "${activeRole.displayName} • ${aiProvider.label}",
                    color = activeRole.primaryColor,
                    fontFamily = MonoFont,
                    fontSize = 10.sp
                )
            }
            IconButton(
                onClick = { viewModel.clearChat() },
                modifier = Modifier.testTag("clear_chat_button")
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Limpiar chat", tint = TextMuted)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceElevated)
                .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Chat Directo IA", "Cola & Live (${queue.size})").forEachIndexed { idx, label ->
                val active = selectedSubTab == idx
                Surface(
                    onClick = { selectedSubTab = idx },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) activeRole.primaryColor.copy(alpha = 0.22f) else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("chat_subtab_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            color = if (active) TextWhite else TextMuted,
                            fontFamily = DisplayFont,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (selectedSubTab == 0) {
            // Quick Command Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                activeRole.commands.forEach { cmd ->
                    SuggestionChip(
                        onClick = { viewModel.sendDirectChatMessage(cmd) },
                        label = {
                            Text(cmd, fontFamily = MonoFont, fontSize = 11.sp, color = activeRole.secondaryColor)
                        },
                        border = BorderStroke(1.dp, activeRole.secondaryColor.copy(alpha = 0.4f)),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        accent = activeRole.primaryColor,
                        onSpeak = { viewModel.speakText(msg.text) }
                    )
                }
                if (isGenerating) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = activeRole.primaryColor
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${activeRole.displayName} pensando...",
                                color = TextMuted,
                                fontFamily = MonoFont,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Composer Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Habla con ${activeRole.shortLabel} o usa !tarot...", fontSize = 13.sp, color = TextDim) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = activeRole.primaryColor,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedContainerColor = SurfaceElevated,
                        unfocusedContainerColor = SurfaceElevated
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field")
                )
                FilledIconButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            viewModel.sendDirectChatMessage(inputText)
                            inputText = ""
                        }
                    },
                    enabled = inputText.isNotBlank(),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = activeRole.primaryColor,
                        contentColor = VoidBlack
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Enviar mensaje")
                }
            }
        } else {
            // Live Feed + VIP Queue View
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (queue.isNotEmpty()) {
                    item {
                        Text(
                            text = "COLA DE PRIORIDAD (${queue.size})",
                            color = CyberGold,
                            fontFamily = MonoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    items(queue, key = { "q_${it.id}" }) { q ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (q.isVip) CyberGold.copy(alpha = 0.14f) else SurfaceCard
                            ),
                            border = BorderStroke(1.dp, if (q.isVip) CyberGold else BorderSubtle)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (q.isVip) "★ @${q.name} • ${q.giftName ?: "VIP"}" else "@${q.name}",
                                        color = if (q.isVip) CyberGold else TextWhite,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = q.message,
                                        color = TextMuted,
                                        fontSize = 11.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (q.tokensValue > 0) {
                                    Text(
                                        text = "+${q.tokensValue}T",
                                        color = CyberGold,
                                        fontFamily = MonoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "FLUJO TIKTOK EN VIVO (${liveFeed.size})",
                        color = activeRole.secondaryColor,
                        fontFamily = MonoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                if (liveFeed.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.Forum, contentDescription = null, tint = TextDim, modifier = Modifier.size(34.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Conecta tu canal en Control o activa el Simulador Demo para ver comentarios y regalos en tiempo real.",
                                    color = TextMuted,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )
                            }
                        }
                    }
                } else {
                    items(liveFeed, key = { it.id }) { entry ->
                        val badgeColor = when (entry.type) {
                            "gift" -> CyberGold
                            "follow" -> StatusOnline
                            "share" -> ElectricBlue
                            else -> activeRole.secondaryColor
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(SurfaceElevated.copy(alpha = 0.85f))
                                .border(1.dp, if (entry.type == "gift") CyberGold.copy(alpha = 0.4f) else BorderSubtle, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "@${entry.user}",
                                        color = badgeColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = entry.timestamp,
                                        color = TextDim,
                                        fontFamily = MonoFont,
                                        fontSize = 9.sp
                                    )
                                }
                                Text(
                                    text = entry.text,
                                    color = TextWhite,
                                    fontSize = 12.sp
                                )
                            }
                            if (entry.type == "chat") {
                                IconButton(
                                    onClick = { viewModel.manualAsk(entry.user, entry.text) },
                                    modifier = Modifier.testTag("reply_feed_item")
                                ) {
                                    Icon(Icons.Rounded.Replay, contentDescription = "Responder", tint = badgeColor, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    accent: Color,
    onSpeak: () -> Unit
) {
    val alignment = if (message.isFromAi) Alignment.Start else Alignment.End
    val bgColor = if (message.isFromAi) SurfaceCard else accent.copy(alpha = 0.2f)
    val borderColor = when {
        message.isVip -> CyberGold.copy(alpha = 0.65f)
        message.isFromAi -> BorderSubtle
        else -> accent.copy(alpha = 0.55f)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Surface(
            color = bgColor,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = message.author,
                        color = if (message.isVip) CyberGold else if (message.isFromAi) accent else TextWhite,
                        fontFamily = DisplayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    if (message.providerTag.isNotBlank()) {
                        Text(
                            text = "${message.providerTag}${if (message.latencyMs > 0) " • ${message.latencyMs}ms" else ""}",
                            color = TextDim,
                            fontFamily = MonoFont,
                            fontSize = 9.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = message.text,
                    color = TextWhite,
                    fontFamily = BodyFont,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                if (message.isFromAi) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = onSpeak,
                            modifier = Modifier.testTag("speak_bubble_button")
                        ) {
                            Icon(
                                Icons.Rounded.VolumeUp,
                                contentDescription = "Leer en voz alta",
                                tint = TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
