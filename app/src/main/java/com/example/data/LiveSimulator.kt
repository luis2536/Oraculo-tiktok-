package com.example.data

import com.example.core.LiveEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Optional audience simulator used ONLY when the user explicitly selects
 * "Simulador Demo" mode to rehearse live games, monetization pitches, and roles.
 */
class LiveSimulator(
    private val scope: CoroutineScope,
    private val onEvent: (LiveEvent) -> Unit,
    private val onLog: (String) -> Unit
) {
    private var job: Job? = null

    private val users = listOf("sofia_m", "diego_dev", "valentina.r", "lucas_gt", "camila_mx", "mateo_x", "nata_vip")
    private val comments = listOf(
        "¿Qué me depara el tarot esta semana?",
        "!suerte",
        "!precio",
        "¿Tendré éxito en mi nuevo proyecto?",
        "A",
        "B",
        "C",
        "D",
        "¡Me encanta este directo!",
        "!reto",
        "¿Cuál es la energía del amor hoy?",
        "!ranking"
    )
    private val gifts = listOf(
        "Rosa 🌹" to 1,
        "Corazón ❤️" to 5,
        "Donut 🍩" to 30,
        "Corona 👑" to 99,
        "Diamante 💎" to 500
    )

    fun start() {
        stop()
        onLog("Simulador Demo iniciado (puedes probar roles, cola VIP y juegos).")
        onEvent(LiveEvent.ViewerCount(124 + Random.nextInt(80)))
        job = scope.launch {
            var tick = 0
            while (isActive) {
                delay(3800L + Random.nextLong(2200L))
                tick++
                val user = users.random()
                when {
                    tick % 4 == 0 -> {
                        val (gift, tokens) = gifts.random()
                        onEvent(LiveEvent.GiftEvent(user, gift, tokens, "SIM"))
                    }
                    tick % 5 == 0 -> {
                        onEvent(LiveEvent.FollowEvent(user))
                        onEvent(LiveEvent.LikeEvent(user, 5 + Random.nextInt(25)))
                    }
                    else -> {
                        onEvent(LiveEvent.ChatComment(user, comments.random(), "SIM"))
                    }
                }
                if (tick % 3 == 0) {
                    onEvent(LiveEvent.ViewerCount(120 + Random.nextInt(140)))
                }
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }
}
