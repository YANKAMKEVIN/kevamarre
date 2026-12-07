package dev.kevin.kevamarre.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kevin.kevamarre.ui.theme.Dimens
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Palette
import dev.kevin.kevamarre.ui.theme.Spacing

/**
 * Étiquette de nœud : un carton couleur de toile au bout biseauté, percé d'un œillet de laiton et noué
 * d'une ficelle, écrit en bleu marine. Elle porte les ressources (étoiles, indices, série) et les légendes.
 */
@Composable
fun KnotTag(
    text: String,
    description: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tint: Color = KevTheme.colors.navy,
) {
    val p = KevTheme.colors
    Row(
        modifier
            .defaultMinSize(minHeight = Dimens.chip)
            .drawBehind { drawTag(p) }
            .padding(start = TAG_START, end = Spacing.m, top = Spacing.xs, bottom = Spacing.xs)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(Dimens.star))
        Text(text, style = KevTheme.type.number.copy(color = p.navy), maxLines = 1)
    }
}

/** Le carton d'étiquette dans toute la zone : biseau et œillet à gauche, ficelle qui part vers le haut. */
fun DrawScope.drawTag(p: Palette) {
    val h = size.height
    val bevel = h * BEVEL
    val outline = h * OUTLINE
    val card =
        Path().apply {
            moveTo(bevel, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, h)
            lineTo(bevel, h)
            lineTo(0f, h - bevel)
            lineTo(0f, bevel)
            close()
        }
    drawPath(card, p.rope)
    drawPath(card, p.ropeDark, style = Stroke(outline))
    val eyelet = Offset(bevel * EYELET_X, h / 2)
    val r = h * EYELET
    drawCircle(p.brass, r * EYELET_RIM, eyelet)
    drawCircle(p.ropeDark, r, eyelet)
    // La ficelle passe dans l'œillet et file vers le haut, hors du carton.
    val twine =
        Path().apply {
            moveTo(eyelet.x, eyelet.y)
            quadraticTo(eyelet.x - h * TWINE_BEND, eyelet.y - h * TWINE_BEND, eyelet.x - h * TWINE_OUT, -h * TWINE_UP)
        }
    drawPath(twine, p.ropeShade, style = Stroke(outline * TWINE_WIDTH, cap = StrokeCap.Round))
}

private val TAG_START = 26.dp
private const val BEVEL = 0.32f
private const val OUTLINE = 0.035f
private const val EYELET_X = 1.25f
private const val EYELET = 0.1f
private const val EYELET_RIM = 1.7f
private const val TWINE_BEND = 0.25f
private const val TWINE_OUT = 0.35f
private const val TWINE_UP = 0.12f
private const val TWINE_WIDTH = 1.6f
