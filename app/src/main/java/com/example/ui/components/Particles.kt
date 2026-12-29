package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import kotlin.math.hypot
import kotlin.random.Random

private class StarParticle(
    var x: Float,
    var y: Float,
    val radius: Float,
    val vx: Float,
    val vy: Float,
    val alpha: Float,
    val colorSlot: Int
)

@Composable
fun ParticleBackground(
    modifier: Modifier = Modifier,
    particleCount: Int = 38,
    colors: List<Color> = listOf(Color(0xFFA855F7), Color(0xFF22D3EE), Color(0xFFFBBF24))
) {
    val particles = remember(particleCount) {
        List(particleCount) {
            StarParticle(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                radius = Random.nextFloat() * 3.2f + 1.1f,
                vx = (Random.nextFloat() - 0.5f) * 0.0012f,
                vy = (Random.nextFloat() - 0.5f) * 0.0012f,
                alpha = Random.nextFloat() * 0.5f + 0.18f,
                colorSlot = Random.nextInt(3)
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "particles")
    val tick by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tick"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val connectDistance = width * 0.17f
        val safeTick = tick // keeps frame clock active

        particles.forEach { p ->
            p.x = (p.x + p.vx + 1f) % 1f
            p.y = (p.y + p.vy + 1f) % 1f
        }

        for (i in particles.indices) {
            val p1 = particles[i]
            val x1 = p1.x * width
            val y1 = p1.y * height
            for (j in i + 1 until particles.size) {
                val p2 = particles[j]
                val x2 = p2.x * width
                val y2 = p2.y * height
                val distance = hypot(x1 - x2, y1 - y2)
                if (distance < connectDistance) {
                    val opacity = (1f - distance / connectDistance) * 0.22f
                    val lineColor = colors.getOrElse(p1.colorSlot) { Color.White }
                    drawLine(
                        color = lineColor.copy(alpha = opacity),
                        start = Offset(x1, y1),
                        end = Offset(x2, y2),
                        strokeWidth = 1.2f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        particles.forEach { p ->
            val c = colors.getOrElse(p.colorSlot) { Color.White }
            val center = Offset(p.x * width, p.y * height)
            drawCircle(color = c.copy(alpha = p.alpha * 0.35f), radius = p.radius * 2.8f, center = center)
            drawCircle(color = Color.White.copy(alpha = p.alpha + (safeTick * 0f)), radius = p.radius, center = center)
        }
    }
}
