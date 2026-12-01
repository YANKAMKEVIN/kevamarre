package dev.kevin.kevamarre.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.sin

/**
 * Décor commun : le ciel de l'aube (ou de la nuit) au-dessus de l'horizon, la mer en dessous,
 * avec ses vaguelettes. Dessiné une fois puis gardé en cache. [horizon] : part de l'écran occupée par le ciel.
 */
@Composable
fun SeaBackground(
    modifier: Modifier = Modifier,
    horizon: Float = 0f,
    content: @Composable BoxScope.() -> Unit,
) {
    val p = KevTheme.colors
    Box(
        modifier
            .fillMaxSize()
            .drawWithCache {
                val waves = wavePaths(size, horizon)
                onDrawBehind { paintSea(p, horizon, waves) }
            },
        content = content,
    )
}

private fun wavePaths(
    size: Size,
    horizon: Float,
): List<Path> {
    val top = size.height * horizon
    val rows = WAVE_ROWS
    val step = (size.height - top) / rows
    return (0 until rows).flatMap { row ->
        val y = top + step * (row + 0.5f)
        val count = 2 + row % 2
        (0 until count).map { i ->
            val length = size.width * (WAVE_MIN + WAVE_VAR * hash(row, i))
            val x0 = (size.width - length) * hash(i + 7, row + 3)
            val bumps = 3
            Path().apply {
                moveTo(x0, y)
                for (k in 0..WAVE_STEPS) {
                    val t = k.toFloat() / WAVE_STEPS
                    lineTo(x0 + length * t, y + (sin(t * bumps * 2 * PI) * step * WAVE_AMP).toFloat())
                }
            }
        }
    }
}

/** Pseudo-hasard stable entre 0 et 1 (le décor est le même à chaque lancement). */
private fun hash(
    a: Int,
    b: Int,
): Float {
    val h = (a * 73_856_093) xor (b * 19_349_663)
    return ((h and 0x7fffffff) % 1000) / 1000f
}

private fun DrawScope.paintSea(
    p: Palette,
    horizon: Float,
    waves: List<Path>,
) {
    val top = size.height * horizon
    if (horizon > 0f) {
        drawRect(Brush.verticalGradient(listOf(p.skyTop, p.skyBottom), 0f, top), size = Size(size.width, top + 1))
        val sun = Offset(size.width * SUN_X, top * SUN_Y)
        val r = size.width * SUN_R
        drawCircle(p.sun.copy(alpha = HALO_ALPHA), r * HALO, sun)
        drawCircle(p.sun, r, sun)
        if (p.night) {
            drawCircle(p.skyTop, r * MOON_BITE, Offset(sun.x + r * MOON_SHIFT, sun.y - r * MOON_SHIFT / 2))
            repeat(STARS) { i ->
                drawCircle(p.sun.copy(alpha = 0.7f), size.width * STAR_R, Offset(size.width * hash(i, 11), top * 0.9f * hash(i, 29)))
            }
        }
    }
    drawRect(Brush.verticalGradient(listOf(p.seaTop, p.seaBottom), top, size.height), Offset(0f, top), Size(size.width, size.height - top))
    val stroke = Stroke(size.width * WAVE_STROKE, cap = StrokeCap.Round)
    waves.forEach { drawPath(it, p.seaLine, style = stroke) }
}

private const val WAVE_ROWS = 9
private const val WAVE_STEPS = 24
private const val WAVE_MIN = 0.1f
private const val WAVE_VAR = 0.14f
private const val WAVE_AMP = 0.045f
private const val WAVE_STROKE = 0.008f
private const val SUN_X = 0.74f
private const val SUN_Y = 0.58f
private const val SUN_R = 0.085f
private const val HALO = 1.7f
private const val HALO_ALPHA = 0.25f
private const val MOON_BITE = 0.85f
private const val MOON_SHIFT = 0.45f
private const val STARS = 14
private const val STAR_R = 0.004f
