package com.example.core

import com.example.TarotCard
import kotlin.random.Random

/**
 * High-speed deterministic Local-First engine for live commands, FAQ rules,
 * trivia bank, spinning wheel prizes, and offline persona fallback.
 */
object LocalCognitiveEngine {

    val defaultBotRules: List<BotRule> = listOf(
        BotRule("r1", "precio", "Nuestros paquetes VIP inician con acceso prioritario en vivo. Escribe !pack para ver detalles.", true),
        BotRule("r2", "pack", "Pack VIP: lectura profunda + prioridad en fila + carta revelada en pantalla. ¡Actívalo con tu ofrenda!", true),
        BotRule("r3", "hola", "¡Bienvenido al live! Escribe tu pregunta o usa !tarot, !juego o !suerte para participar.", true),
        BotRule("r4", "gracias", "¡Gracias a ti por la energía increíble en el directo! Que se te multiplique.", true)
    )

    val wheelPrizes: List<WheelPrize> = listOf(
        WheelPrize("Lectura VIP", "Tirada prioritaria completa con carta 3D", 0xFFA855F7),
        WheelPrize("Doble Puntos", "Tus próximas 2 interacciones valen x2", 0xFF10B981),
        WheelPrize("Saludo Épico", "Mención especial con voz y efecto aura", 0xFF22D3EE),
        WheelPrize("Mini Reto", "El chat elige una pregunta secreta en vivo", 0xFFEC4899),
        WheelPrize("Carta Oro", "Revelación rápida de El Sol para tu semana", 0xFFFBBF24),
        WheelPrize("Oferta Flash", "Descuento exclusivo VIP durante 2 minutos", 0xFFF43F5E)
    )

    val triviaBank: List<TriviaQuestion> = listOf(
        TriviaQuestion(1, "TECNOLOGÍA", "¿Qué lenguaje es famoso por seguridad de memoria sin recolector de basura?", listOf("Rust", "PHP", "Ruby", "Visual Basic"), 0),
        TriviaQuestion(2, "TAROT", "¿Qué Arcano Mayor simboliza nuevos comienzos y dar un salto de fe?", listOf("La Torre", "El Loco", "El Ermitaño", "La Luna"), 1),
        TriviaQuestion(3, "GAMING", "¿Qué significa el término 'GG' al terminar una partida?", listOf("Good Game", "Great Gear", "Go Go", "Gold Gift"), 0),
        TriviaQuestion(4, "ASTRONOMÍA", "¿Cuál es el planeta más grande del sistema solar?", listOf("Saturno", "Marte", "Júpiter", "Neptuno"), 2),
        TriviaQuestion(5, "IA", "¿Qué componente permite a un modelo decidir qué palabras son más relevantes?", listOf("Atención", "Compresión", "Raster", "Pixelado"), 0),
        TriviaQuestion(6, "CULTURA", "¿Cuántos Arcanos Mayores tiene un mazo clásico de tarot?", listOf("18", "22", "24", "36"), 1),
        TriviaQuestion(7, "NEGOCIOS", "¿Qué métrica mide el porcentaje de visitantes que compran?", listOf("Latencia", "Conversión", "Ping", "FPS"), 1),
        TriviaQuestion(8, "VIDEOJUEGOS", "¿Cuál fue la primera consola de Sony?", listOf("PS2", "PSP", "PlayStation", "Vita"), 2)
    )

    fun matchCustomRule(message: String, rules: List<BotRule>): BotRule? {
        val normalized = message.lowercase().trim()
        return rules.firstOrNull { rule ->
            rule.enabled && rule.keyword.isNotBlank() && normalized.contains(rule.keyword.lowercase().trim())
        }
    }

    fun handleCommand(
        rawMessage: String,
        username: String,
        role: PersonaRole,
        offerTitle: String,
        offerPrice: String,
        topLeader: String?,
        card: TarotCard
    ): String? {
        val cmd = rawMessage.trim().lowercase().split(" ").firstOrNull() ?: return null
        return when (cmd) {
            "!ayuda", "!help" -> "Comandos activos: ${role.commands.joinToString(" ")} o escribe tu pregunta directa."
            "!tarot" -> "@$username tu carta es ${card.name} (${card.meaning}): ${card.description}"
            "!suerte" -> {
                val pct = 58 + Random.nextInt(42)
                "@$username tu índice de suerte hoy marca $pct por ciento bajo ${card.name}."
            }
            "!amor" -> "@$username ${card.name} señala: habla claro hoy, la respuesta que buscas está más cerca de lo que crees."
            "!precio", "!pack", "!oferta" -> "$offerTitle por $offerPrice. Escribe 'quiero' o apoya en el live para activar tu cupo VIP."
            "!vip" -> "@$username los regalos de TikTok te suben al primer puesto de la cola con lectura extendida."
            "!ranking", "!top" -> if (topLeader != null) "El líder actual del directo es @$topLeader. ¡Sube en el ranking con tus interacciones!" else "Aún no hay líder; ¡sé el primero en comentar o enviar regalo!"
            "!juego", "!trivia" -> "Trivia activa en pantalla: responde A, B, C o D en el chat para sumar puntos."
            "!reto" -> "@$username tu reto rápido: comenta tu meta de esta semana en tres palabras y fija la intención."
            "!chiste", "!roast" -> "@$username las cartas dicen que tu señal de suerte es fuerte, pero tu WiFi de decisiones necesita reinicio."
            else -> null
        }
    }

    fun generateLocalReply(
        role: PersonaRole,
        username: String,
        prompt: String,
        card: TarotCard,
        isVip: Boolean,
        giftName: String?,
        offerTitle: String,
        offerPrice: String
    ): String {
        val cleanPrompt = prompt.trim().lowercase()
        val prefix = if (isVip && !giftName.isNullOrBlank()) "Gracias por $giftName, @$username. " else "@$username, "
        return when (role) {
            PersonaRole.ORACLE -> when {
                cleanPrompt.contains("amor") || cleanPrompt.contains("pareja") ->
                    "${prefix}${card.name} ilumina el vínculo: suelta la duda y escucha la señal que llega pronto."
                cleanPrompt.contains("dinero") || cleanPrompt.contains("trabajo") ->
                    "${prefix}con ${card.name} se abre una puerta de avance; ordena tu plan y da el primer paso hoy."
                else ->
                    "${prefix}${card.name} (${card.meaning}) guía tu momento: ${card.description}"
            }
            PersonaRole.GAMER -> listOf(
                "${prefix}¡combo épico activado! Misión de hoy: foco total, cero miedo y a subir de nivel.",
                "${prefix}¡GG en puerta! La jugada ganadora se decide con calma y velocidad en el momento clave.",
                "${prefix}¡modo jefe desbloqueado! Participa en la trivia con A, B, C o D para dominar el ranking."
            ).random()
            PersonaRole.SALES -> listOf(
                "${prefix}excelente momento para entrar: $offerTitle está disponible por $offerPrice con prioridad inmediata.",
                "${prefix}el cupo VIP se asigna por orden de llegada; escribe !pack para asegurar $offerTitle hoy.",
                "${prefix}invierte en claridad y velocidad: $offerTitle ($offerPrice) te pone primero en la fila del live."
            ).random()
            PersonaRole.COMEDIAN -> listOf(
                "${prefix}el algoritmo aprobó tu pregunta con nueve de diez, pero recomienda tomar agua y dormir temprano.",
                "${prefix}tu energía está en nivel legendario; solo falta dejar de ignorar las señales obvias del chat.",
                "${prefix}predicción oficial: hoy ganas una risa, un buen dato y cero excusas para brillar en vivo."
            ).random()
        }
    }

    fun generateYesNoPrediction(question: String): Pair<String, String> {
        val answers = listOf(
            "SÍ ROTUNDO" to "Las señales están alineadas; avanza con confianza.",
            "PROBABLEMENTE SÍ" to "Buen momento si mantienes disciplina y claridad.",
            "ESPERA UNA SEÑAL" to "Falta un dato clave antes de dar el paso final.",
            "NO POR AHORA" to "Protege tu energía y replantea la estrategia.",
            "GIRO SORPRESA" to "El resultado será mejor de lo que imaginas si improvisas."
        )
        val idx = if (question.isBlank()) Random.nextInt(answers.size) else kotlin.math.abs(question.hashCode() + System.currentTimeMillis().toInt()) % answers.size
        return answers[idx]
    }
}
