package com.example.core

import com.example.TarotCard
import kotlin.math.abs

object TarotDeck {
    val cards: List<TarotCard> = listOf(
        TarotCard(
            id = "mago",
            name = "El Mago",
            mainColorHex = "#22D3EE",
            secondaryColorHex = "#A855F7",
            runicSymbolName = "mago",
            meaning = "MANIFESTACIÓN",
            description = "Todas las herramientas están frente a ti; ejecuta con enfoque y verás resultados rápidos."
        ),
        TarotCard(
            id = "sol",
            name = "El Sol",
            mainColorHex = "#FBBF24",
            secondaryColorHex = "#F97316",
            runicSymbolName = "sol",
            meaning = "ÉXITO Y CLARIDAD",
            description = "Victoria luminosa, visibilidad y energía en alza para tus proyectos y relaciones."
        ),
        TarotCard(
            id = "estrella",
            name = "La Estrella",
            mainColorHex = "#34D399",
            secondaryColorHex = "#3B82F6",
            runicSymbolName = "estrella",
            meaning = "ESPERANZA",
            description = "Después de la tormenta llega una señal clara que te abre un ciclo nuevo."
        ),
        TarotCard(
            id = "luna",
            name = "La Luna",
            mainColorHex = "#818CF8",
            secondaryColorHex = "#6D28D9",
            runicSymbolName = "luna",
            meaning = "INTUICIÓN",
            description = "No todo se revela de golpe; confía en tu instinto antes de firmar o decidir."
        ),
        TarotCard(
            id = "torre",
            name = "La Torre",
            mainColorHex = "#F43F5E",
            secondaryColorHex = "#991B1B",
            runicSymbolName = "torre",
            meaning = "CAMBIO SÚBITO",
            description = "Lo frágil cae para liberar espacio; de ese giro nace tu versión más fuerte."
        ),
        TarotCard(
            id = "fuerza",
            name = "La Fuerza",
            mainColorHex = "#84CC16",
            secondaryColorHex = "#059669",
            runicSymbolName = "fuerza",
            meaning = "DOMINIO INTERIOR",
            description = "Tu calma vale más que la prisa; lideras esta etapa con temple y corazón."
        ),
        TarotCard(
            id = "rueda",
            name = "La Rueda",
            mainColorHex = "#F59E0B",
            secondaryColorHex = "#A855F7",
            runicSymbolName = "mundo",
            meaning = "GIRO DE SUERTE",
            description = "Un movimiento inesperado inclina la balanza a tu favor esta semana."
        ),
        TarotCard(
            id = "mundo",
            name = "El Mundo",
            mainColorHex = "#A855F7",
            secondaryColorHex = "#22D3EE",
            runicSymbolName = "mundo",
            meaning = "PLENITUD",
            description = "Cierre magistral de ciclo y expansión hacia nuevas oportunidades."
        ),
        TarotCard(
            id = "emperador",
            name = "El Emperador",
            mainColorHex = "#FB7185",
            secondaryColorHex = "#F59E0B",
            runicSymbolName = "fuerza",
            meaning = "ESTRUCTURA",
            description = "Orden, disciplina y estrategia financiera abren puertas sólidas."
        ),
        TarotCard(
            id = "enamorados",
            name = "Los Enamorados",
            mainColorHex = "#EC4899",
            secondaryColorHex = "#F472B6",
            runicSymbolName = "estrella",
            meaning = "DECISIÓN CLAVE",
            description = "Una conexión auténtica pide honestidad total y elegir con valentía."
        ),
        TarotCard(
            id = "carro",
            name = "El Carro",
            mainColorHex = "#06B6D4",
            secondaryColorHex = "#3B82F6",
            runicSymbolName = "sol",
            meaning = "IMPULSO",
            description = "Avance veloz y determinación: mantén el rumbo y supera cualquier obstáculo."
        ),
        TarotCard(
            id = "muerte",
            name = "La Transformación",
            mainColorHex = "#94A3B8",
            secondaryColorHex = "#475569",
            runicSymbolName = "muerte",
            meaning = "RENACIMIENTO",
            description = "Suelta el hábito viejo; el renacer que viene multiplica tu energía."
        )
    )

    fun drawFor(seed: String, salt: Int = 0): TarotCard {
        val raw = (seed.lowercase().hashCode() xor (salt * 31))
        val idx = if (raw == Int.MIN_VALUE) 0 else abs(raw) % cards.size
        return cards[idx]
    }
}
