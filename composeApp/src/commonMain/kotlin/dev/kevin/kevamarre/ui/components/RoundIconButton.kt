package dev.kevin.kevamarre.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevamarre.ui.theme.Dimens
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Palette
import dev.kevin.kevamarre.ui.theme.Spacing
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Bouton à icône (pause, annuler, indice…) : une galette de cordage lovée à plat, l'icône en bleu marine
 * au centre. [highlighted] : la galette est cerclée d'une bouée. [badge] : un compteur peint sur une petite bouée.
 */
@Composable
fun RoundIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    badge: String? = null,
    highlighted: Boolean = false,
) {
    val p = KevTheme.colors
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f, tween(PRESS_MS))
    Box(modifier.size(Dimens.iconButton), contentAlignment = Alignment.Center) {
        Box(
            modifier =
                Modifier
                    .size(Dimens.iconButton)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }.alpha(if (enabled) 1f else DISABLED_ALPHA)
                    .drawBehind { drawCoil(p, highlighted) }
                    .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                        feedback()
                        onClick()
                    },
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = contentDescription, tint = p.navy, modifier = Modifier.size(Dimens.icon))
        }
        if (badge != null) {
            Text(
                badge,
                style = KevTheme.type.label.copy(color = p.buoyWhite),
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .defaultMinSize(minWidth = Spacing.xl, minHeight = Spacing.xl)
                        .drawBehind {
                            val r = size.minDimension / 2
                            drawCircle(p.buoyDeep, r, center)
                            drawCircle(p.buoy, r * BADGE_FACE, center)
                            drawCircle(p.buoyWhite, r * BADGE_RING, center, style = Stroke(r * BADGE_STROKE))
                        }.padding(horizontal = Spacing.s, vertical = Spacing.xxs),
            )
        }
    }
}

/**
 * Une galette de cordage vue de dessus : un tour extérieur aux torons marqués, un cœur clair pour l'icône.
 * [highlighted] : le tour extérieur devient une bouée rouge et blanche.
 */
private fun DrawScope.drawCoil(
    p: Palette,
    highlighted: Boolean,
) {
    val r = size.minDimension / 2
    val turn = r * TURN
    drawCircle(p.ropeDark, r, center)
    if (highlighted) {
        drawRingBuoy(center, r, p)
        drawCircle(p.rope, r * BUOY_HOLE, center)
        return
    }
    drawCircle(p.ropeShade, r - r * GAP, center)
    drawCircle(p.rope, r - turn / 2, center, style = Stroke(turn - r * GAP * 2))
    // Torons du tour extérieur, en biais.
    for (i in 0 until STRANDS) {
        val a = i * 2 * PI.toFloat() / STRANDS
        val inner = r - turn + r * GAP
        val outer = r - r * GAP
        val from = center + Offset(cos(a) * inner, sin(a) * inner)
        val to = center + Offset(cos(a + TWIST) * outer, sin(a + TWIST) * outer)
        drawLine(p.ropeShade, from, to, r * STRAND)
    }
    // Le cœur : un second tour plus serré, puis le centre clair.
    drawCircle(p.ropeDark, r - turn, center)
    drawCircle(p.rope, r - turn - r * GAP, center)
    drawCircle(p.ropeShade, (r - turn) * CORE_LINE, center, style = Stroke(r * GAP))
}

private const val PRESSED_SCALE = 0.88f
private const val PRESS_MS = 70
private const val DISABLED_ALPHA = 0.4f
private const val TURN = 0.27f
private const val GAP = 0.04f
private const val STRANDS = 18
private const val TWIST = 0.22f
private const val STRAND = 0.05f
private const val CORE_LINE = 0.86f
private const val BADGE_FACE = 0.9f
private const val BADGE_RING = 0.8f
private const val BUOY_HOLE = 0.5f
private const val BADGE_STROKE = 0.07f
