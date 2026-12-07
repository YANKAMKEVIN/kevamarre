package dev.kevin.kevamarre.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Palette
import kotlin.math.roundToInt

/**
 * La planche à nœuds : un panneau de bois sombre verni, fait de lattes jointes et vissé de laiton aux coins,
 * comme celui où les marins exposent leurs nœuds. Elle remplace partout les cartes arrondies ; le texte
 * s'y lit en couleur de corde ([Palette.onBoard]). Dessinée une fois puis gardée en cache.
 */
@Composable
fun KnotBoard(
    modifier: Modifier = Modifier,
    screws: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val p = KevTheme.colors
    Box(
        modifier.drawWithCache {
            val edge = EDGE.toPx()
            val corner = CORNER.toPx()
            val seams = boardSeams(size, LATH.toPx())
            val grain = boardGrain(size, seams, corner)
            val screw = if (screws && size.minDimension > MIN_FOR_SCREWS.toPx()) SCREW.toPx() else 0f
            onDrawBehind { paintBoard(p, BoardLook(edge, corner, screw), seams, grain) }
        },
        content = content,
    )
}

/** Mesures d'une planche, en pixels. */
private class BoardLook(
    val edge: Float,
    val corner: Float,
    val screw: Float,
)

/** Hauteurs des joints entre lattes (des lattes de hauteur à peu près égale à [lath]). */
private fun boardSeams(
    size: Size,
    lath: Float,
): List<Float> {
    val count = (size.height / lath).roundToInt().coerceAtLeast(1)
    val step = size.height / count
    return (1 until count).map { it * step }
}

/** Veines du bois : deux ondulations douces par latte, toujours les mêmes. */
private fun boardGrain(
    size: Size,
    seams: List<Float>,
    margin: Float,
): List<Path> {
    val edges = listOf(0f) + seams + size.height
    val span = size.width - 2 * margin
    if (span <= 0f) return emptyList()
    return edges.zipWithNext().flatMapIndexed { i, (top, bottom) ->
        val h = bottom - top
        (0 until GRAIN_LINES).map { k ->
            val y = top + h * (GRAIN_FROM + GRAIN_SPREAD * grainHash(i, k))
            val amp = h * GRAIN_AMP
            Path().apply {
                moveTo(margin, y)
                for (s in 1..GRAIN_WAVES) {
                    val x = margin + span * s / GRAIN_WAVES
                    val c = margin + span * (s - 0.5f) / GRAIN_WAVES
                    quadraticTo(c, y + if ((s + k) % 2 == 0) amp else -amp, x, y)
                }
            }
        }
    }
}

private fun DrawScope.paintBoard(
    p: Palette,
    look: BoardLook,
    seams: List<Float>,
    grain: List<Path>,
) {
    val e = look.edge
    drawRoundRect(p.boardSeam, cornerRadius = CornerRadius(look.corner))
    drawRoundRect(
        Brush.verticalGradient(listOf(p.board, p.boardDeep)),
        Offset(e, e),
        Size(size.width - 2 * e, size.height - 2 * e),
        CornerRadius((look.corner - e).coerceAtLeast(0f)),
    )
    grain.forEach { drawPath(it, p.boardGrain, style = Stroke(e * GRAIN_STROKE)) }
    seams.forEach { y ->
        drawLine(p.boardSeam, Offset(e, y), Offset(size.width - e, y), e)
        drawLine(p.boardGrain, Offset(e, y + e), Offset(size.width - e, y + e), e * HIGHLIGHT)
    }
    val s = look.screw
    if (s <= 0f) return
    val inset = s * SCREW_INSET
    val right = size.width - inset
    val bottom = size.height - inset
    for (c in listOf(Offset(inset, inset), Offset(right, inset), Offset(inset, bottom), Offset(right, bottom))) {
        drawCircle(p.boardSeam, s * SCREW_RIM, c)
        drawCircle(p.brass, s, c)
        drawLine(p.boardSeam, c + Offset(-s * SLOT, -s * SLOT_TILT), c + Offset(s * SLOT, s * SLOT_TILT), s * SLOT_WIDTH)
    }
}

/** Pseudo-hasard stable entre 0 et 1 (la planche a toujours le même grain). */
private fun grainHash(
    a: Int,
    b: Int,
): Float {
    val h = (a * 92_821 + 7) xor (b * 68_917 + 13)
    return ((h and 0x7fffffff) % 1000) / 1000f
}

private val EDGE = 2.dp
private val CORNER = 6.dp
private val LATH = 40.dp
private val SCREW = 3.dp
private val MIN_FOR_SCREWS = 40.dp
private const val GRAIN_LINES = 2
private const val GRAIN_WAVES = 3
private const val GRAIN_FROM = 0.22f
private const val GRAIN_SPREAD = 0.56f
private const val GRAIN_AMP = 0.08f
private const val GRAIN_STROKE = 0.6f
private const val HIGHLIGHT = 0.5f
private const val SCREW_INSET = 2.6f
private const val SCREW_RIM = 1.3f
private const val SLOT = 0.62f
private const val SLOT_TILT = 0.25f
private const val SLOT_WIDTH = 0.38f
