package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.OracleViewModel
import com.example.core.ConnectionStatus
import com.example.core.PersonaRole
import com.example.ui.components.AudioWaveform
import com.example.ui.components.PersonaStage3D
import com.example.ui.theme.*

@Composable
fun StageScreen(
    viewModel: OracleViewModel,
    onOpenManualAsk: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeRole by viewModel.activeRole.collectAsState()
    val status by viewModel.connectionStatus.collectAsState()
    val isFullscreen by viewModel.isFullscreen.collectAsState()
    val isStreamMode by viewModel.isStreamMode.collectAsState()
    val isTalking by viewModel.isOracleTalking.collectAsState()
    val isGenerating by viewModel.isGeneratingAi.collectAsState()
    val activeReading by viewModel.activeReading.collectAsState()
    val queue by viewModel.queue.collectAsState()
    val totalTokens by viewModel.totalTokensEarned.collectAsState()
    val totalGifts by viewModel.totalGiftsReceived.collectAsState()
    val lastGift by viewModel.lastGiftEvent.collectAsState()
    val offerGoal by viewModel.offerGoalTokens.collectAsState()
    val giftBurstNonce by viewModel.giftBurstNonce.collectAsState()
    val telemetry by viewModel.telemetry.collectAsState()
    val tiktokUser by viewModel.tiktokUser.collectAsState()

    val accent by animateColorAsState(activeRole.primaryColor, tween(400), label = "stage_acc")
    val goalProgress = (totalTokens.toFloat() / offerGoal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Sleek Top Status Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 6.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(SurfaceElevated.copy(alpha = 0.85f))
                .border(1.dp, if (isStreamMode) CyberRose.copy(alpha = 0.6f) else BorderSubtle, RoundedCornerShape(18.dp))
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                val dotColor = when (status) {
                    ConnectionStatus.CONNECTED -> StatusOnline
                    ConnectionStatus.CONNECTING, ConnectionStatus.RECONNECTING -> StatusConnecting
                    ConnectionStatus.ERROR -> StatusOffline
                    ConnectionStatus.DISCONNECTED -> TextDim
                }
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (isStreamMode) "LIVE • ${tiktokUser.ifBlank { "@live" }}" else "${status.label} • ${activeRole.badge}",
                        color = TextWhite,
                        fontFamily = MonoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (telemetry.viewers > 0 || status == ConnectionStatus.CONNECTED) {
                        Text(
                            text = "${telemetry.viewers} viewers • ${telemetry.wsPingMs.takeIf { it > 0 }?.let { "${it}ms" } ?: "local"}",
                            color = TextMuted,
                            fontFamily = MonoFont,
                            fontSize = 9.sp
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { viewModel.toggleStreamMode(!isStreamMode) },
                    modifier = Modifier.testTag("toggle_stream_mode_button")
                ) {
                    Icon(
                        imageVector = if (isStreamMode) Icons.Rounded.VideocamOff else Icons.Rounded.LiveTv,
                        contentDescription = "Modo Live",
                        tint = if (isStreamMode) CyberRose else CyberGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = { viewModel.toggleFullscreen(!isFullscreen) },
                    modifier = Modifier.testTag("toggle_fullscreen_button")
                ) {
                    Icon(
                        imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        contentDescription = "Pantalla Completa",
                        tint = if (isFullscreen) StatusOnline else TextWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (!isStreamMode) {
                    IconButton(
                        onClick = onOpenManualAsk,
                        modifier = Modifier.testTag("manual_ask_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = "Pregunta o Regalo VIP",
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 2. Role Switcher Pills (4 Interactive AI Personas)
        if (!isStreamMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PersonaRole.entries.forEach { role ->
                    val selected = role == activeRole
                    Surface(
                        onClick = { viewModel.selectRole(role) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) role.primaryColor.copy(alpha = 0.24f) else SurfaceCard.copy(alpha = 0.72f),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) role.primaryColor else BorderSubtle
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("role_chip_${role.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(role.primaryColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = role.shortLabel,
                                color = if (selected) TextWhite else TextMuted,
                                fontFamily = DisplayFont,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // 3. Monetization Goal & Token Ticker Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard.copy(alpha = 0.8f)),
            border = BorderStroke(1.dp, activeRole.tertiaryColor.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = lastGift?.let { "✨ $it" } ?: activeRole.callToAction,
                        color = if (lastGift != null) CyberGold else TextWhite,
                        fontFamily = BodyFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "$totalTokens/$offerGoal T • $totalGifts VIP",
                        color = CyberGold,
                        fontFamily = MonoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { goalProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50)),
                    color = accent,
                    trackColor = Color.White.copy(alpha = 0.08f)
                )
            }
        }

        // 4. Giant Interactive 3D Persona Stage (drag to rotate in real time!)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            PersonaStage3D(
                role = activeRole,
                isTalking = isTalking || isGenerating,
                giftBurstNonce = giftBurstNonce,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle role tag chip at top-center
            Surface(
                color = VoidBlack.copy(alpha = 0.65f),
                shape = CircleShape,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 4.dp)
            ) {
                Text(
                    text = "${activeRole.displayName.uppercase()} • ARRASTRA PARA 3D",
                    color = TextMuted,
                    fontFamily = MonoFont,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // 5. Compact Queue Preview Strip (VIP highlighted)
        if (queue.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(queue.take(6), key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (item.isVip) CyberGold.copy(alpha = 0.18f) else SurfaceCard.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, if (item.isVip) CyberGold else BorderSubtle)
                    ) {
                        Text(
                            text = if (item.isVip) "★ @${item.name} (${item.tokensValue}T)" else "@${item.name}",
                            color = if (item.isVip) CyberGold else TextWhite,
                            fontFamily = MonoFont,
                            fontSize = 10.sp,
                            fontWeight = if (item.isVip) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // 6. Active Speech / AI Response Banner
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceElevated.copy(alpha = 0.92f)),
            border = BorderStroke(1.4.dp, accent.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val reading = activeReading
                if (reading != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (reading.isVip) "★ VIP @${reading.user}" else "RESPONDIENDO @${reading.user}",
                            color = if (reading.isVip) CyberGold else accent,
                            fontFamily = DisplayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (reading.providerTag.isNotBlank()) {
                            Text(
                                text = reading.providerTag,
                                color = TextMuted,
                                fontFamily = MonoFont,
                                fontSize = 9.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    AudioWaveform(
                        isPlaying = isTalking,
                        modifier = Modifier.height(22.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "\"${reading.text}\"",
                        color = TextWhite,
                        fontFamily = BodyFont,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center
                    )
                    if (isTalking) {
                        Spacer(modifier = Modifier.height(4.dp))
                        TextButton(
                            onClick = { viewModel.stopSpeech() },
                            modifier = Modifier.testTag("stop_speech_button")
                        ) {
                            Icon(Icons.Rounded.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Detener voz", fontSize = 12.sp)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isGenerating) "PROCESANDO RESPUESTA IA..." else "LISTO PARA INTERACTUAR",
                                color = accent,
                                fontFamily = MonoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = activeRole.tagline,
                                color = TextMuted,
                                fontFamily = BodyFont,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (activeRole == PersonaRole.ORACLE) {
                                    viewModel.drawRandomTarotCard()
                                } else {
                                    viewModel.triggerSalesPitch()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = VoidBlack),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("stage_primary_action_button")
                        ) {
                            Icon(
                                imageVector = if (activeRole == PersonaRole.ORACLE) Icons.Rounded.AutoAwesome else Icons.Rounded.Campaign,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (activeRole == PersonaRole.ORACLE) "Carta" else "Pitch",
                                fontFamily = DisplayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
