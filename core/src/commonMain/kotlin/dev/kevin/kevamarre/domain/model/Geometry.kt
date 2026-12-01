package dev.kevin.kevamarre.domain.model

import kotlin.math.hypot

/** Point du plan de jeu, en unités de quai : x de 0 à [BOARD_W], y de 0 à [BOARD_H]. */
data class Point(
    val x: Double,
    val y: Double,
) {
    fun distanceTo(o: Point): Double = hypot(x - o.x, y - o.y)
}

const val BOARD_W = 100.0
const val BOARD_H = 120.0

/** Géométrie des cordages : un cordage tendu est un segment entre deux bittes. */
object Geometry {
    private fun orient(
        a: Point,
        b: Point,
        c: Point,
    ): Double = (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)

    /** Vrai si les segments [a,b] et [c,d] se coupent en un point intérieur aux deux. */
    fun segmentsCross(
        a: Point,
        b: Point,
        c: Point,
        d: Point,
    ): Boolean {
        val d1 = orient(c, d, a)
        val d2 = orient(c, d, b)
        val d3 = orient(a, b, c)
        val d4 = orient(a, b, d)
        return d1 * d2 < 0 && d3 * d4 < 0
    }

    /** Point de croisement de deux segments qui se coupent (pour y dessiner l'éclat du nœud). */
    fun intersection(
        a: Point,
        b: Point,
        c: Point,
        d: Point,
    ): Point {
        val denom = (b.x - a.x) * (d.y - c.y) - (b.y - a.y) * (d.x - c.x)
        if (denom == 0.0) return Point((a.x + b.x) / 2, (a.y + b.y) / 2)
        val t = ((c.x - a.x) * (d.y - c.y) - (c.y - a.y) * (d.x - c.x)) / denom
        return Point(a.x + t * (b.x - a.x), a.y + t * (b.y - a.y))
    }

    /** Distance du point p au segment [a,b]. */
    fun distanceToSegment(
        p: Point,
        a: Point,
        b: Point,
    ): Double {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val len2 = dx * dx + dy * dy
        if (len2 == 0.0) return p.distanceTo(a)
        val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / len2).coerceIn(0.0, 1.0)
        return p.distanceTo(Point(a.x + t * dx, a.y + t * dy))
    }
}
