package dev.kevin.kevamarre.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.kevin.kevamarre.ui.theme.Palette

/**
 * Un bout de cordage le long de [path] : contour sombre, corps couleur de corde, torons marqués en tirets.
 * C'est la matière commune des nœuds, des surliures et des curseurs.
 */
fun DrawScope.drawRope(
    path: Path,
    width: Float,
    p: Palette,
    color: Color = p.rope,
) {
    drawPath(path, p.ropeDark, style = Stroke(width * (1 + OUTLINE), cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(
        path,
        p.ropeShade,
        style =
            Stroke(
                width * STRAND,
                cap = StrokeCap.Butt,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(width * DASH_ON, width * DASH_OFF)),
            ),
    )
}

/**
 * Une surliure : quelques tours de corde serrés autour d'une plaque, centrés sur [x], de [top] à [bottom].
 * Les tours sont marqués en biais, comme une vraie corde enroulée.
 */
fun DrawScope.drawLashing(
    x: Float,
    top: Float,
    bottom: Float,
    width: Float,
    p: Palette,
) {
    val left = x - width / 2
    val height = bottom - top
    val corner = CornerRadius(width * LASH_CORNER)
    val edge = width * LASH_EDGE
    drawRoundRect(p.ropeDark, Offset(left - edge, top - edge), Size(width + 2 * edge, height + 2 * edge), corner)
    drawRoundRect(p.rope, Offset(left, top), Size(width, height), corner)
    val turns = (height / (width * TURN)).toInt().coerceAtLeast(2)
    val step = height / turns
    for (i in 1 until turns) {
        val y = top + step * i
        drawLine(p.ropeShade, Offset(left, y - step * SLANT), Offset(left + width, y + step * SLANT), width * TURN_LINE)
    }
}

private const val OUTLINE = 0.28f
private const val STRAND = 0.34f
private const val DASH_ON = 0.55f
private const val DASH_OFF = 0.5f
private const val LASH_CORNER = 0.3f
private const val LASH_EDGE = 0.1f
private const val TURN = 0.5f
private const val SLANT = 0.32f
private const val TURN_LINE = 0.14f
