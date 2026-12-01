package dev.kevin.kevamarre.domain.level

import dev.kevin.kevamarre.domain.model.BOARD_H
import dev.kevin.kevamarre.domain.model.BOARD_W
import dev.kevin.kevamarre.domain.model.Capstan
import dev.kevin.kevamarre.domain.model.Geometry
import dev.kevin.kevamarre.domain.model.Point
import dev.kevin.kit.random.Mulberry32
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sign
import kotlin.math.sin

/** Ce qui occupe le centre du bassin. */
enum class Inner { NONE, BUOY, RING, CAPSTAN, TWO_CAPSTANS }

/** Disposition des bittes d'un niveau. */
data class Layout(
    val bollards: List<Point>,
    val capstans: List<Capstan>,
)

/**
 * Dispositions des bittes : un quai en anneau (ovale ou bassin presque carré) et, au centre, rien, une bouée,
 * un second anneau ou des cabestans. Toute disposition est « lisible » : bittes assez espacées pour le doigt,
 * et aucun cordage tendu ne passe sur une bitte étrangère.
 */
object Layouts {
    const val MIN_SPACING = 15.5
    const val MIN_CLEARANCE = 3.4
    const val CAPSTAN_RADIUS = 11.5
    private const val CAPSTAN_SLOTS = 3
    private const val CX = BOARD_W / 2
    private const val CY = BOARD_H / 2
    private const val RX = 41.0
    private const val RY = 51.0
    private const val TRIES = 150
    private const val CAPSTAN_Y = 104.5
    private const val INNER_TRIES = 120
    private const val INNER_W = 44.0
    private const val INNER_H = 60.0

    /** Nombre de bittes posées au centre pour ce choix. */
    fun innerCount(
        inner: Inner,
        total: Int,
    ): Int =
        when (inner) {
            Inner.NONE -> 0
            Inner.BUOY -> 1
            Inner.RING -> if (total >= 11) 4 else 3
            Inner.CAPSTAN -> CAPSTAN_SLOTS
            Inner.TWO_CAPSTANS -> CAPSTAN_SLOTS * 2
        }

    /** Construit une disposition lisible de [total] bittes, ou null si le hasard n'en trouve pas. */
    fun build(
        total: Int,
        inner: Inner,
        rng: Mulberry32,
    ): Layout? {
        repeat(TRIES) {
            val candidate = candidate(total, inner, rng)
            if (candidate.bollards.size == total && isReadable(candidate.bollards, candidate.capstans)) return candidate
        }
        return null
    }

    private fun candidate(
        total: Int,
        inner: Inner,
        rng: Mulberry32,
    ): Layout {
        val innerN = innerCount(inner, total)
        val outerN = total - innerN
        val square = rng.next() < 0.4 && capstanCount(inner) == 0
        val squareness = if (square) 3.2 else 2.0
        val phase = rng.next() * 2 * PI
        val points = ArrayList<Point>()
        for (i in 0 until outerN) {
            val a = phase + 2 * PI * i / outerN + (rng.next() - 0.5) * 0.16
            points += snap(superEllipse(a, squareness, if (capstanCount(inner) > 0) SHORT else FULL))
        }
        val capstans = ArrayList<Capstan>()
        when (inner) {
            Inner.NONE -> Unit
            Inner.BUOY, Inner.RING -> repeat(innerN) { sample(points, rng) { listOf(it) } }
            Inner.CAPSTAN, Inner.TWO_CAPSTANS -> {
                // Les cabestans sont sur le quai du bas, hors de l'anneau : aucun cordage de l'anneau ne les survole.
                val hubs = if (inner == Inner.CAPSTAN) listOf(CX + (rng.next() - 0.5) * 30) else listOf(CX - 24, CX + 24)
                for (x in hubs) {
                    val first = points.size
                    val phase = rng.next() * 2 * PI
                    for (i in 0 until CAPSTAN_SLOTS) {
                        val a = phase + 2 * PI * i / CAPSTAN_SLOTS
                        points += Point(round2(x + CAPSTAN_RADIUS * cos(a)), round2(CAPSTAN_Y + CAPSTAN_RADIUS * sin(a)))
                    }
                    capstans += Capstan(List(CAPSTAN_SLOTS) { first + it })
                }
            }
        }
        return Layout(points, capstans)
    }

    /** Cherche au hasard, dans le bassin, une place lisible pour un groupe de bittes ; les ajoute si elle existe. */
    private fun sample(
        points: MutableList<Point>,
        rng: Mulberry32,
        group: (Point) -> List<Point>,
    ): Boolean {
        repeat(INNER_TRIES) {
            val center = snap(Point(CX + (rng.next() - 0.5) * INNER_W, CY + (rng.next() - 0.5) * INNER_H))
            val added = group(center)
            if (isReadable(points + added)) {
                points += added
                return true
            }
        }
        return false
    }

    private fun capstanCount(inner: Inner) =
        when (inner) {
            Inner.CAPSTAN -> 1
            Inner.TWO_CAPSTANS -> 2
            else -> 0
        }

    /** Anneau du quai : centre et demi-hauteur (plus court quand le bas du quai porte des cabestans). */
    private class Oval(
        val cy: Double,
        val ry: Double,
    )

    private val FULL = Oval(CY, RY)
    private val SHORT = Oval(42.0, 33.0)

    private fun superEllipse(
        angle: Double,
        n: Double,
        oval: Oval,
    ): Point {
        val c = cos(angle)
        val s = sin(angle)
        return Point(CX + RX * sign(c) * abs(c).pow(2 / n), oval.cy + oval.ry * sign(s) * abs(s).pow(2 / n))
    }

    private fun snap(p: Point) = Point(round(p.x), round(p.y))

    private fun round2(v: Double) = round(v * 2) / 2

    /**
     * Bittes assez espacées, et aucune bitte trop près d'un cordage tendu entre deux autres
     * (sauf entre bittes d'un même cabestan, qui forment un seul objet).
     */
    fun isReadable(
        points: List<Point>,
        capstans: List<Capstan> = emptyList(),
    ): Boolean {
        val n = points.size
        val group = IntArray(n) { i -> capstans.indexOfFirst { i in it.slots } }
        for (i in 0 until n) for (j in i + 1 until n) if (points[i].distanceTo(points[j]) < MIN_SPACING) return false
        for (i in 0 until n) {
            for (j in i + 1 until n) {
                for (k in 0 until n) {
                    if (k == i || k == j) continue
                    if (group[k] >= 0 && (group[k] == group[i] || group[k] == group[j])) continue
                    if (Geometry.distanceToSegment(points[k], points[i], points[j]) < MIN_CLEARANCE) return false
                }
            }
        }
        return true
    }
}
