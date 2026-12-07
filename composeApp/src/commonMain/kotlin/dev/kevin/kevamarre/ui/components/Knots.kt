package dev.kevin.kevamarre.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import dev.kevin.kevamarre.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Les nœuds exposés sur la planche à nœuds de l'accueil : un par entrée du menu. */
enum class Knot {
    /** Nœud de chaise : une boucle qui ne glisse pas (le quai du jour, qu'on retrouve chaque jour). */
    CHAISE,

    /** Nœud de huit : le nœud d'arrêt qu'on apprend en premier (la carte des quais). */
    HUIT,

    /** Nœud plat : deux boucles entrelacées (l'album des pavillons). */
    PLAT,
}

/** Dessine [knot] en cordage dans toute la zone (repère de 0 à 1 sur la plus petite dimension, centré). */
fun DrawScope.drawKnot(
    knot: Knot,
    p: Palette,
) {
    val side = size.minDimension
    val origin = Offset((size.width - side) / 2, (size.height - side) / 2)
    val width = side * ROPE
    knotPaths(knot).forEach { points ->
        val path =
            Path().apply {
                points.forEachIndexed { i, (x, y) ->
                    val at = origin + Offset(x * side, y * side)
                    if (i == 0) moveTo(at.x, at.y) else lineTo(at.x, at.y)
                }
            }
        drawRope(path, width, p)
    }
}

/**
 * Tracés de chaque nœud, en brins successifs (le brin suivant passe par-dessus le précédent).
 * Pures listes de points : testables et identiques sur toutes les plateformes.
 */
internal fun knotPaths(knot: Knot): List<List<Pair<Float, Float>>> =
    when (knot) {
        Knot.HUIT -> listOf(figureEight())
        Knot.PLAT -> reefKnot()
        Knot.CHAISE -> bowline()
    }

/** Un huit couché sur la hauteur (lemniscate de Gerono), avec ses deux bouts libres. */
private fun figureEight(): List<Pair<Float, Float>> {
    val loop =
        (0..STEPS).map { k ->
            val t = (k.toFloat() / STEPS) * 2 * PI.toFloat() + PI.toFloat() / 2
            val x = 0.5f + EIGHT_W * sin(2 * t) / 2
            val y = 0.5f - EIGHT_H * sin(t)
            x to y
        }
    return listOf(0.4f to 0f) + loop + listOf(0.6f to 0f)
}

/** Deux ganses entrelacées, l'une ouverte à gauche, l'autre à droite. */
private fun reefKnot(): List<List<Pair<Float, Float>>> {
    fun bight(
        from: Float,
        turn: Float,
        top: Float,
    ): List<Pair<Float, Float>> {
        val bottom = top + BIGHT
        val r = BIGHT / 2
        val arc =
            (0..STEPS / 2).map { k ->
                val a = (k.toFloat() / (STEPS / 2)) * PI.toFloat()
                val dir = if (turn > from) 1f else -1f
                (turn + dir * r * sin(a)) to (top + r - r * cos(a))
            }
        return listOf(from to top) + arc + listOf(from to bottom)
    }
    return listOf(bight(0.02f, 0.58f, 0.26f), bight(0.98f, 0.42f, 0.42f))
}

/** Une boucle fermée en bas, le dormant qui monte, le tour mort et le courant qui fait le tour du dormant. */
private fun bowline(): List<List<Pair<Float, Float>>> {
    val eye = ellipse(0.5f, 0.32f, 0.17f, 0.09f)
    val standing = listOf(0.5f to 0f, 0.5f to 0.47f)
    val loop = ellipse(0.5f, 0.71f, 0.28f, 0.24f)
    val around = ellipse(0.5f, 0.3f, 0.12f, 0.12f, PI.toFloat() / 2, -PI.toFloat() / 2, STEPS / 2)
    val tail = listOf(0.6f to 0.5f, 0.62f to 0.34f) + around.drop(1) + listOf(0.38f to 0.42f)
    return listOf(eye, standing, loop, tail)
}

/** Points d'une ellipse (ou d'un arc de [from] à [to], angle 0 en haut, sens horaire). */
private fun ellipse(
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    from: Float = 0f,
    to: Float = 2 * PI.toFloat(),
    steps: Int = STEPS,
): List<Pair<Float, Float>> =
    (0..steps).map { k ->
        val a = from + (to - from) * k / steps
        (cx + rx * sin(a)) to (cy - ry * cos(a))
    }

private const val STEPS = 40
private const val ROPE = 0.085f
private const val EIGHT_W = 0.62f
private const val EIGHT_H = 0.42f
private const val BIGHT = 0.32f
