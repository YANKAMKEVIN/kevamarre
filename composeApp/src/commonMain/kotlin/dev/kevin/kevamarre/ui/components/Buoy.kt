package dev.kevin.kevamarre.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lettrage de bouée : le texte peint en blanc sur un flotteur rouge aux deux bouts blancs.
 * Sert au titre du jeu, aux titres d'écran et au titre de la victoire.
 */
@Composable
fun BuoyLettering(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    cap: Dp = CAP,
) {
    val p = KevTheme.colors
    Text(
        text,
        style = style.copy(color = p.buoyWhite),
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier =
            modifier
                .drawBehind { drawBuoyBand(p, cap.toPx(), rounded = true) }
                .padding(horizontal = cap + LETTER_GAP, vertical = VERTICAL),
    )
}

/**
 * Un flotteur peint dans toute la zone : corps rouge, bouts blancs de largeur [cap], liseré sombre.
 * [rounded] : bouts en demi-cercle (flotteur) ; sinon coins à peine arrondis (bandeau).
 */
fun DrawScope.drawBuoyBand(
    p: Palette,
    cap: Float,
    rounded: Boolean,
) {
    val corner = if (rounded) size.height / 2 else size.height * BAND_CORNER
    val outline = size.height * OUTLINE
    drawRoundRect(p.buoyDeep, cornerRadius = CornerRadius(corner))
    val inner = Size(size.width - 2 * outline, size.height - 2 * outline)
    val shape =
        Path().apply {
            addRoundRect(
                RoundRect(
                    outline,
                    outline,
                    outline + inner.width,
                    outline + inner.height,
                    CornerRadius((corner - outline).coerceAtLeast(0f)),
                ),
            )
        }
    clipPath(shape) {
        drawRect(p.buoy)
        drawRect(p.buoyWhite, Offset.Zero, Size(cap, size.height))
        drawRect(p.buoyWhite, Offset(size.width - cap, 0f), Size(cap, size.height))
        // Reflet peint sur le haut du flotteur.
        val shine = Size(size.width - 2 * cap, size.height * SHINE)
        drawRect(p.buoyWhite.copy(alpha = SHINE_ALPHA), Offset(cap, size.height * SHINE_TOP), shine)
    }
}

/**
 * Une bouée couronne vue de face : huit secteurs rouges et blancs, liseré sombre et sa ligne de vie en corde,
 * tenue par quatre surliures. Dessinée dans un cercle de rayon [radius] autour de [center].
 */
fun DrawScope.drawRingBuoy(
    center: Offset,
    radius: Float,
    p: Palette,
) {
    val ring = radius * RING
    val mid = radius - ring / 2 - radius * LINE_ROOM
    val box = Size(mid * 2, mid * 2)
    val topLeft = center - Offset(mid, mid)
    drawCircle(p.buoyDeep, mid + ring / 2, center, style = Stroke(radius * EDGE * 2))
    for (i in 0 until SECTORS) {
        val color = if (i % 2 == 0) p.buoy else p.buoyWhite
        drawArc(color, i * SWEEP - SWEEP / 2, SWEEP, false, topLeft, box, style = Stroke(ring))
    }
    drawCircle(p.buoyDeep, mid - ring / 2, center, style = Stroke(radius * EDGE * 2))
    // Ligne de vie : une corde autour de la couronne, saisie aux quatre secteurs blancs.
    val line = radius * LINE
    drawCircle(p.ropeDark, radius - line, center, style = Stroke(line * 1.5f))
    drawCircle(p.rope, radius - line, center, style = Stroke(line))
    for (i in 0 until SECTORS step 2) {
        val angle = (i * SWEEP + SWEEP) * PI.toFloat() / HALF_TURN
        val reach = radius - ring * HOLD
        val at = center + Offset(cos(angle) * reach, sin(angle) * reach)
        drawCircle(p.ropeDark, line * KNOT, at)
        drawCircle(p.rope, line * (KNOT - 0.4f), at)
    }
}

private val CAP = 16.dp
private val LETTER_GAP = 10.dp
private val VERTICAL = 6.dp
private const val BAND_CORNER = 0.16f
private const val OUTLINE = 0.05f
private const val SHINE_ALPHA = 0.16f
private const val SHINE_TOP = 0.12f
private const val SHINE = 0.18f
private const val SECTORS = 8
private const val SWEEP = 360f / SECTORS
private const val RING = 0.42f
private const val LINE_ROOM = 0.08f
private const val EDGE = 0.04f
private const val LINE = 0.07f
private const val HOLD = 0.62f
private const val KNOT = 1.6f
private const val HALF_TURN = 180f
