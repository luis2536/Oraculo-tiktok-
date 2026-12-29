package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.PersonaRole
import com.example.ui.theme.DisplayFont
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive 3D/4D Persona Stage:
 * - Touch drag rotates the 3D avatar head & stage in real time with spring return
 * - Multi-harmonic organic breathing, levitation & role-colored rim lighting
 * - Orbiting 3D cards / holo-props, articulated cyber-energy arcs
 * - Audio-reactive neural voice halo synced to TTS speaking state
 * - Explosive gift shockwave burst when TikTok tokens arrive
 */
@Composable
fun PersonaStage3D(
    role: PersonaRole,
    isTalking: Boolean,
    giftBurstNonce: Int,
    modifier: Modifier = Modifier
) {
    val primaryColor by animateColorAsState(role.primaryColor, tween(450), label = "stage_primary")
    val secondaryColor by animateColorAsState(role.secondaryColor, tween(450), label = "stage_secondary")
    val tertiaryColor by animateColorAsState(role.tertiaryColor, tween(450), label = "stage_tertiary")

    val infiniteTransition = rememberInfiniteTransition(label = "stage3d_clock")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (isTalking) 2400 else 6800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val voicePulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isTalking) 380 else 1800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "voicePulse"
    )

    // Interactive user drag rotation (smoothly springs back to center)
    var targetDragX by remember { mutableFloatStateOf(0f) }
    var targetDragY by remember { mutableFloatStateOf(0f) }
    val dragRotY by animateFloatAsState(targetDragX, spring(dampingRatio = 0.62f, stiffness = 180f), label = "dragY")
    val dragRotX by animateFloatAsState(targetDragY, spring(dampingRatio = 0.62f, stiffness = 180f), label = "dragX")

    // Gift shockwave burst animation
    val burstProgress = remember { Animatable(1f) }
    LaunchedEffect(giftBurstNonce) {
        if (giftBurstNonce > 0) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(1f, animationSpec = tween(950, easing = FastOutSlowInEasing))
        }
    }

    val talkingBoost = if (isTalking) 1f + voicePulse * 0.085f else 1f + sin(phase * 2f) * 0.022f
    val levitateDp = sin(phase * 1.5f) * (if (isTalking) 9f else 6f)
    val autoRotX = sin(phase) * (if (isTalking) 9f else 5.5f)
    val autoRotY = cos(phase * 0.9f) * (if (isTalking) 12f else 7.5f)
    val autoRotZ = sin(phase * 0.5f) * (if (isTalking) 2.2f else 1.2f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { targetDragX = 0f; targetDragY = 0f },
                    onDragCancel = { targetDragX = 0f; targetDragY = 0f }
                ) { change, dragAmount ->
                    change.consume()
                    targetDragX = (targetDragX + dragAmount.x * 0.25f).coerceIn(-28f, 28f)
                    targetDragY = (targetDragY - dragAmount.y * 0.2f).coerceIn(-22f, 22f)
                }
            }
    ) {
        // 1. Volumetric radial aura backdrop
        Box(
            modifier = Modifier
                .fillMaxSize(0.92f)
                .scale(talkingBoost * (if (burstProgress.value < 1f) 1.15f else 1f))
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = if (isTalking) 0.42f else 0.26f),
                            secondaryColor.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        // 2. 3D Orbital Rings, Sacred Hex, Floating Cards, Energy Hands & Gift Shockwave
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = size.minDimension / 2f

            // Tilted outer orbital ring
            withTransform({
                rotate(degrees = (phase * 18f) + dragRotY * 0.6f, pivot = Offset(cx, cy))
                scale(scaleX = 1.0f, scaleY = 0.44f, pivot = Offset(cx, cy))
            }) {
                drawCircle(
                    color = primaryColor.copy(alpha = 0.38f),
                    radius = maxR * 0.94f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Counter-rotating dashed precision ring
            withTransform({
                rotate(degrees = -(phase * 28f) - dragRotY * 0.4f, pivot = Offset(cx, cy))
                scale(scaleX = 1.0f, scaleY = 0.62f, pivot = Offset(cx, cy))
            }) {
                drawCircle(
                    color = secondaryColor.copy(alpha = 0.32f),
                    radius = maxR * 0.86f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.3.dp.toPx())
                )
            }

            // 3D Hex matrix ring behind avatar
            val hexPath = Path()
            val hexR = maxR * 0.78f
            for (v in 0 until 6) {
                val a = (v * 60.0) * (PI / 180.0) + phase * 0.65
                val px = cx + (hexR * cos(a)).toFloat()
                val py = cy + (hexR * sin(a) * 0.66f).toFloat()
                if (v == 0) hexPath.moveTo(px, py) else hexPath.lineTo(px, py)
            }
            hexPath.close()
            drawPath(hexPath, color = tertiaryColor.copy(alpha = 0.28f), style = Stroke(width = 1.2.dp.toPx()))

            // Voice-reactive radial EQ ticks around the character
            val tickCount = 32
            val innerTickR = maxR * 0.66f
            for (i in 0 until tickCount) {
                val angle = (i * (2 * PI / tickCount)) + phase * 0.3
                val wave = abs(sin(phase * (if (isTalking) 7f else 2f) + i * 0.65f))
                val len = if (isTalking) (6.dp.toPx() + wave * 14.dp.toPx()) else (3.dp.toPx() + wave * 4.dp.toPx())
                val start = Offset(
                    cx + (innerTickR * cos(angle)).toFloat(),
                    cy + (innerTickR * sin(angle)).toFloat()
                )
                val end = Offset(
                    cx + ((innerTickR + len) * cos(angle)).toFloat(),
                    cy + ((innerTickR + len) * sin(angle)).toFloat()
                )
                drawLine(
                    color = (if (i % 2 == 0) primaryColor else secondaryColor).copy(alpha = if (isTalking) 0.85f else 0.3f),
                    start = start,
                    end = end,
                    strokeWidth = if (isTalking) 2.4.dp.toPx() else 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Orbiting 3D Tarot / Hologram Cards
            val cardCount = 4
            val orbitR = maxR * 0.87f
            for (i in 0 until cardCount) {
                val base = (i * (360f / cardCount)) * (PI / 180.0)
                val z = sin(base + phase).toFloat()
                val rad = orbitR * (1f + 0.08f * z)
                val angle = base + phase * 0.72 + (dragRotY * 0.012)
                val x = cx + rad * cos(angle).toFloat()
                val y = cy + rad * sin(angle).toFloat() * 0.42f + (dragRotX * 0.6f)
                val sf = 0.68f + 0.32f * z
                val spin = abs(sin(phase * 1.4f + i)).coerceAtLeast(0.22f)
                val w = 22.dp.toPx() * sf * spin
                val h = 34.dp.toPx() * sf
                val rot = (angle * 180.0 / PI).toFloat() + 90f

                withTransform({
                    translate(x, y)
                    rotate(rot)
                }) {
                    drawRoundRect(
                        color = primaryColor.copy(alpha = 0.28f + 0.2f * z),
                        topLeft = Offset(-w / 2f, -h / 2f),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(4.dp.toPx())
                    )
                    drawRoundRect(
                        color = tertiaryColor.copy(alpha = 0.75f),
                        topLeft = Offset(-w / 2f, -h / 2f),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }
            }

            // Articulated left/right energy nodes ("cyber hands" aura orbs)
            val handMult = if (isTalking) 1.35f else 0.75f
            val lPos = Offset(
                size.width * 0.12f + cos(phase * 1.1f) * 8.dp.toPx() * handMult,
                size.height * 0.74f + sin(phase * 2.1f) * 10.dp.toPx() * handMult
            )
            val rPos = Offset(
                size.width * 0.88f + sin(phase * 1.1f) * 8.dp.toPx() * handMult,
                size.height * 0.74f + cos(phase * 2.1f) * 10.dp.toPx() * handMult
            )
            listOf(lPos to primaryColor, rPos to secondaryColor).forEach { (pos, col) ->
                drawCircle(
                    brush = Brush.radialGradient(listOf(col.copy(alpha = 0.75f), Color.Transparent), pos, 26.dp.toPx()),
                    radius = 26.dp.toPx(),
                    center = pos
                )
                drawCircle(color = Color.White, radius = 4.5.dp.toPx(), center = pos)
                drawCircle(color = col, radius = 9.dp.toPx(), center = pos, style = Stroke(width = 1.6.dp.toPx()))
            }

            // Gift Token Shockwave Burst
            val bp = burstProgress.value
            if (bp < 0.99f) {
                val alpha = (1f - bp).coerceIn(0f, 1f)
                drawCircle(
                    color = tertiaryColor.copy(alpha = alpha * 0.9f),
                    radius = maxR * (0.5f + bp * 0.7f),
                    center = Offset(cx, cy),
                    style = Stroke(width = (6.dp.toPx() * alpha).coerceAtLeast(1f))
                )
                val sparks = 14
                for (s in 0 until sparks) {
                    val sa = s * (2 * PI / sparks) + bp * 0.8
                    val sr = maxR * (0.45f + bp * 0.65f)
                    val sp = Offset(cx + (sr * cos(sa)).toFloat(), cy + (sr * sin(sa)).toFloat())
                    drawCircle(color = if (s % 2 == 0) tertiaryColor.copy(alpha = alpha) else primaryColor.copy(alpha = alpha), radius = 4.dp.toPx() * alpha, center = sp)
                }
            }
        }

        // 3. Interactive 3D Character Portrait Frame (with Coil AsyncImage & Preview guard)
        val previewPainter = if (LocalInspectionMode.current) painterResource(role.avatarRes) else null

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxHeight(0.68f)
                .aspectRatio(1f)
                .offset(y = levitateDp.dp)
                .scale(talkingBoost)
                .graphicsLayer {
                    rotationX = autoRotX + dragRotX
                    rotationY = autoRotY + dragRotY
                    rotationZ = autoRotZ
                    cameraDistance = 14f * density
                    shadowElevation = 28f
                    shape = CircleShape
                    clip = false
                }
        ) {
            // Neon metallic rim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Color(0xFF0A0A14))
                    .border(
                        width = if (isTalking) 3.dp else 2.dp,
                        brush = Brush.sweepGradient(listOf(primaryColor, secondaryColor, tertiaryColor, primaryColor)),
                        shape = CircleShape
                    )
                    .padding(3.dp)
            ) {
                AsyncImage(
                    model = role.avatarRes,
                    contentDescription = role.displayName,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )

                // Subtle bottom vignette for voice indicator legibility
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.65f to Color.Transparent,
                                1f to Color.Black.copy(alpha = if (isTalking) 0.65f else 0.32f)
                            )
                        )
                )
            }

            // Live speaking pill floating cleanly at chin-level edge of frame
            if (isTalking) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 10.dp)
                        .clip(CircleShape)
                        .background(Color(0xE60B0A16))
                        .border(1.5.dp, primaryColor, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "HABLANDO",
                        color = tertiaryColor,
                        fontFamily = DisplayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 1.4.sp
                    )
                }
            }
        }
    }
}
