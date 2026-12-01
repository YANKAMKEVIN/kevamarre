package dev.kevin.kevamarre.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Nombre de formes distinctes : chaque cordage a la sienne, en plus de sa couleur. */
internal const val GLYPHS = 7

/** Forme propre au cordage [shape] : rond, carré, triangle, losange, croix, étoile, hexagone. */
internal fun glyphPath(
    shape: Int,
    c: Offset,
    r: Float,
): Path =
    when (((shape % GLYPHS) + GLYPHS) % GLYPHS) {
        0 -> Path().apply { addOval(Rect(c, r * 0.88f)) }
        1 -> Path().apply { addRect(Rect(c, r * 0.76f)) }
        2 -> polygon(c, r * 1.08f, 3, -PI / 2)
        3 -> polygon(c, r, 4, -PI / 2)
        4 -> cross(c, r * 0.92f)
        5 -> star(c, r * 1.1f)
        else -> polygon(c, r * 0.95f, 6, 0.0)
    }

private fun polygon(
    c: Offset,
    r: Float,
    sides: Int,
    start: Double,
): Path =
    Path().apply {
        for (i in 0 until sides) {
            val a = start + 2 * PI * i / sides
            val x = c.x + r * cos(a).toFloat()
            val y = c.y + r * sin(a).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

private fun star(
    c: Offset,
    r: Float,
): Path =
    Path().apply {
        for (i in 0 until STAR_POINTS * 2) {
            val a = -PI / 2 + PI * i / STAR_POINTS
            val rr = if (i % 2 == 0) r else r * STAR_INNER
            val x = c.x + rr * cos(a).toFloat()
            val y = c.y + rr * sin(a).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

private fun cross(
    c: Offset,
    r: Float,
): Path {
    val t = r * CROSS_ARM
    return Path().apply {
        addRect(Rect(c.x - t, c.y - r, c.x + t, c.y + r))
        addRect(Rect(c.x - r, c.y - t, c.x + r, c.y + t))
    }
}

private const val STAR_POINTS = 5
private const val STAR_INNER = 0.48f
private const val CROSS_ARM = 0.36f
