package dev.kevin.kevamarre.ui.home

import kotlin.math.PI
import kotlin.math.sin

/**
 * Le tangage de la bouée-titre à l'ouverture de l'accueil : quelques balancements qui s'amortissent, puis
 * plus rien. Pure fonction du temps écoulé : au-delà de [DURATION_MS] (et avant 0), l'angle est nul et
 * l'écran n'a plus aucune raison de se redessiner.
 */
object BuoySway {
    const val DURATION_MS = 2_400

    /** Inclinaison la plus forte, en degrés (au premier balancement). */
    const val MAX_DEGREES = 7f

    /** Soulèvement le plus fort, en fraction de la hauteur d'une bouée. */
    const val MAX_LIFT = 0.08f

    private const val SWINGS = 2.5f

    /** Inclinaison (degrés, sens horaire) à [elapsedMs] millisecondes de l'ouverture. */
    fun angle(elapsedMs: Float): Float {
        if (elapsedMs <= 0f || elapsedMs >= DURATION_MS) return 0f
        val t = elapsedMs / DURATION_MS
        return MAX_DEGREES * damping(t) * sin(t * SWINGS * 2 * PI.toFloat())
    }

    /** Soulèvement (0 à [MAX_LIFT]) : la bouée remonte au bout de chaque balancement, puis se pose. */
    fun lift(elapsedMs: Float): Float {
        if (elapsedMs <= 0f || elapsedMs >= DURATION_MS) return 0f
        val t = elapsedMs / DURATION_MS
        val wave = sin(t * SWINGS * 2 * PI.toFloat())
        return MAX_LIFT * damping(t) * wave * wave
    }

    private fun damping(t: Float): Float = (1 - t) * (1 - t)
}
