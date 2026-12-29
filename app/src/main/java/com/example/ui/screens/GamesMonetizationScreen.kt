package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.OracleViewModel
import com.example.core.LocalCognitiveEngine
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun GamesMonetizationScreen(
    viewModel: OracleViewModel,
    modifier: Modifier = Modifier
) {
    val activeRole by viewModel.activeRole.collectAsState()
    val triviaState by viewModel.triviaState.collectAsState()
    val lastPrize by viewModel.lastWheelPrize.collectAsState()
    val yesNoResult by viewModel.yesNoResult.collectAsState()
    val contributors by viewModel.contributors.collectAsState()
    val offerTitle by viewModel.offerTitle.collectAsState()
    val offerPrice by viewModel.offerPrice.collectAsState()
    val offerGoal by viewModel.offerGoalTokens.collectAsState()
    val totalTokens by viewModel.totalTokensEarned.collectAsState()

    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val prizes = remember { LocalCognitiveEngine.wheelPrizes }
    val wheelRotation = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var yesNoInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Juegos & Monetización",
            color = TextWhite,
            fontFamily = DisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp
        )

        // 1. Ruleta Interactiva de Retos & Premios VIP
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, activeRole.primaryColor.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "RULETA DE PREMIOS VIP",
                    color = CyberGold,
                    fontFamily = DisplayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier.size(196.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val diameter = size.minDimension
                        val radius = diameter / 2f
                        val sweep = 360f / prizes.size
                        rotate(degrees = wheelRotation.value) {
                            prizes.forEachIndexed { idx, prize ->
                                drawArc(
                                    color = Color(prize.colorHex).copy(alpha = 0.88f),
                                    startAngle = idx * sweep - 90f,
                                    sweepAngle = sweep,
                                    useCenter = true,
                                    topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f),
                                    size = Size(diameter, diameter)
                                )
                                drawArc(
                                    color = VoidBlack,
                                    startAngle = idx * sweep - 90f,
                                    sweepAngle = sweep,
                                    useCenter = true,
                                    topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f),
                                    size = Size(diameter, diameter),
                                    style = Stroke(width = 3f)
                                )
                            }
                        }
                        // Outer ring
                        drawCircle(color = CyberGold, radius = radius - 1f, style = Stroke(width = 4.dp.toPx()))
                        // Top pointer triangle
                        val ptr = Path().apply {
                            moveTo(size.width / 2f, 18.dp.toPx())
                            lineTo(size.width / 2f - 10.dp.toPx(), -2.dp.toPx())
                            lineTo(size.width / 2f + 10.dp.toPx(), -2.dp.toPx())
                            close()
                        }
                        drawPath(ptr, color = TextWhite)
                    }

                    Surface(
                        shape = CircleShape,
                        color = VoidBlack,
                        border = BorderStroke(2.dp, CyberGold),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Casino, contentDescription = null, tint = CyberGold, modifier = Modifier.size(26.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Compact legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    prizes.chunked(2).forEach { pair ->
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            pair.forEach { p ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color(p.colorHex)))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(p.label, color = TextMuted, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }

                if (lastPrize != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Resultado: ${lastPrize!!.label} — ${lastPrize!!.detail}",
                        color = CyberGold,
                        fontFamily = BodyFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    enabled = !isSpinning,
                    onClick = {
                        isSpinning = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        scope.launch {
                            val winnerIdx = Random.nextInt(prizes.size)
                            val sweep = 360f / prizes.size
                            val spins = 360f * 5f
                            val targetMod = 360f - (winnerIdx * sweep + sweep / 2f)
                            val currentBase = wheelRotation.value - (wheelRotation.value % 360f)
                            wheelRotation.animateTo(
                                targetValue = currentBase + spins + targetMod,
                                animationSpec = tween(2900, easing = CubicBezierEasing(0.12f, 0.85f, 0.18f, 1f))
                            )
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.onWheelSpinFinished(prizes[winnerIdx])
                            isSpinning = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = activeRole.primaryColor, contentColor = VoidBlack),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("spin_wheel_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isSpinning) "GIRANDO..." else "GIRAR RULETA",
                        fontFamily = DisplayFont,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 2. Trivia Interactiva en Vivo (el chat responde A, B, C, D)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, activeRole.secondaryColor.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TRIVIA EN VIVO • ${triviaState.question.category}",
                        color = activeRole.secondaryColor,
                        fontFamily = MonoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                    Text(
                        text = "Aciertos: ${triviaState.correctHits}",
                        color = StatusOnline,
                        fontFamily = MonoFont,
                        fontSize = 10.sp
                    )
                }
                Text(
                    text = triviaState.question.question,
                    color = TextWhite,
                    fontFamily = DisplayFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                val letters = listOf("A", "B", "C", "D")
                val totalVotes = triviaState.votes.sum().coerceAtLeast(1)
                triviaState.question.options.forEachIndexed { idx, opt ->
                    val isCorrect = idx == triviaState.question.correctIndex
                    val borderColor = when {
                        triviaState.revealed && isCorrect -> StatusOnline
                        else -> BorderSubtle
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (triviaState.revealed && isCorrect) StatusOnline.copy(alpha = 0.16f) else SurfaceElevated)
                            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${letters[idx]}) $opt",
                            color = TextWhite,
                            fontSize = 12.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                        val pct = (triviaState.votes[idx] * 100) / totalVotes
                        Text(
                            text = "${triviaState.votes[idx]} ($pct%)",
                            color = TextMuted,
                            fontFamily = MonoFont,
                            fontSize = 10.sp
                        )
                    }
                }
                if (triviaState.lastWinner != null) {
                    Text(
                        text = "Último acierto: @${triviaState.lastWinner}",
                        color = CyberGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.revealTriviaAnswer() },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("trivia_reveal_button")
                    ) {
                        Text("Revelar", fontSize = 12.sp)
                    }
                    Button(
                        onClick = { viewModel.nextTriviaQuestion() },
                        colors = ButtonDefaults.buttonColors(containerColor = activeRole.secondaryColor, contentColor = VoidBlack),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("trivia_next_button")
                    ) {
                        Text("Siguiente", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. Oráculo Sí / No Cuántico
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "PREDICCIÓN SÍ / NO RÁPIDA",
                    color = NeonPink,
                    fontFamily = MonoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
                OutlinedTextField(
                    value = yesNoInput,
                    onValueChange = { yesNoInput = it },
                    placeholder = { Text("Ej: ¿Cierro ese contrato hoy?", fontSize = 12.sp, color = TextDim) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { viewModel.askYesNoOracle(yesNoInput) },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPink, contentColor = VoidBlack),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("yes_no_button")
                ) {
                    Text("Consultar Oráculo", fontWeight = FontWeight.Bold)
                }
                if (yesNoResult != null) {
                    Surface(
                        color = NeonPink.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NeonPink.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(yesNoResult!!.first, color = NeonPink, fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(yesNoResult!!.second, color = TextWhite, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // 4. Oferta Comercial & Pitch AI
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "OFERTA ACTIVA & CIERRE AI",
                    color = CyberGold,
                    fontFamily = MonoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
                Text(offerTitle, color = TextWhite, fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    text = "Precio: $offerPrice • Meta: $totalTokens / $offerGoal Tokens",
                    color = TextMuted,
                    fontSize = 12.sp
                )
                Button(
                    onClick = { viewModel.triggerSalesPitch() },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberGold, contentColor = VoidBlack),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("launch_pitch_button")
                ) {
                    Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Lanzar Pitch en Vivo", fontWeight = FontWeight.Bold)
                }
            }
        }

        // 5. Ranking Top Colaboradores VIP
        if (contributors.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "TOP COLABORADORES",
                        color = activeRole.primaryColor,
                        fontFamily = MonoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                    contributors.take(5).forEachIndexed { idx, c ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}. ${if (c.isVip) "★ " else ""}@${c.name}",
                                color = if (c.isVip) CyberGold else TextWhite,
                                fontSize = 12.5.sp,
                                fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Normal
                            )
                            Text(
                                text = "${c.score} pts${if (c.tokens > 0) " • ${c.tokens}T" else ""}",
                                color = TextMuted,
                                fontFamily = MonoFont,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}
