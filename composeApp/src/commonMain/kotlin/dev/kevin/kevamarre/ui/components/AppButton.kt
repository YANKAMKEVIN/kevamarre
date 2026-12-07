package dev.kevin.kevamarre.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.kevin.kevamarre.ui.theme.Dimens
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Palette
import dev.kevin.kevamarre.ui.theme.Spacing
import kotlin.math.roundToInt

/** Rangs de bouton : la plaque peinte en rouge de bouée est réservée à l'action principale de l'écran. */
enum class ButtonStyle { MAIN, SOFT, DANGER }

/**
 * Plaque de bois cordée : une latte posée sur son épaisseur, tenue à chaque bout par une surliure de corde.
 * Principale : peinte en rouge de bouée, lettrage blanc. Secondaire : pin clair, lettrage pyrogravé.
 * Elle s'enfonce sous le doigt dès le contact, joue le son d'interface et un effleurement haptique.
 * [caption] : une seconde ligne, plus petite, sous le verbe (par exemple le niveau).
 */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.SOFT,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    caption: String? = null,
) {
    val p = KevTheme.colors
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sink by animateFloatAsState(if (pressed) 1f else 0f, tween(PRESS_MS))
    val look = plankLook(style, p)
    val textStyle =
        when {
            style != ButtonStyle.MAIN -> KevTheme.type.button
            text.length > LONG_LABEL -> KevTheme.type.buttonBig.copy(fontSize = KevTheme.type.button.fontSize * LONG_SCALE)
            else -> KevTheme.type.buttonBig
        }
    val lipPx = Dimens.buttonLip
    Row(
        modifier =
            modifier
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .defaultMinSize(minHeight = if (style == ButtonStyle.MAIN) Dimens.mainButtonHeight else Dimens.buttonHeight)
                .drawBehind { drawPlank(look, p, lipPx.toPx(), sink) }
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                    feedback()
                    onClick()
                }.padding(horizontal = PLANK_PADDING)
                .padding(bottom = lipPx)
                .offset { IntOffset(0, (lipPx.toPx() * sink).roundToInt()) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterHorizontally),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = look.ink, modifier = Modifier.size(Dimens.icon))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text, style = textStyle.copy(color = look.ink), textAlign = TextAlign.Center, maxLines = 2)
            if (caption != null) {
                Text(caption, style = KevTheme.type.label.copy(color = look.ink), textAlign = TextAlign.Center, maxLines = 1)
            }
        }
    }
}

/** Couleurs d'une plaque : face, épaisseur (dessous) et lettrage. */
internal data class PlankLook(
    val face: Color,
    val edge: Color,
    val ink: Color,
)

internal fun plankLook(
    style: ButtonStyle,
    p: Palette,
): PlankLook =
    when (style) {
        ButtonStyle.MAIN -> PlankLook(p.buoy, p.buoyDeep, p.buoyWhite)
        ButtonStyle.SOFT -> PlankLook(p.pine, p.pineDeep, p.burnt)
        ButtonStyle.DANGER -> PlankLook(p.buoyDeep, p.boardSeam, p.buoyWhite)
    }

/** La plaque dans toute la zone : épaisseur, face enfoncée de [sink], filet peint et deux surliures. */
private fun DrawScope.drawPlank(
    look: PlankLook,
    p: Palette,
    lip: Float,
    sink: Float,
) {
    val corner = CornerRadius(PLANK_CORNER.toPx())
    val face = Size(size.width, size.height - lip)
    drawRoundRect(look.edge, Offset(0f, lip), face, corner)
    val at = Offset(0f, lip * sink)
    drawRoundRect(Brush.verticalGradient(listOf(lighten(look.face), look.face), at.y, at.y + face.height), at, face, corner)
    val inset = TRIM_INSET.toPx()
    drawRoundRect(
        look.ink.copy(alpha = TRIM_ALPHA),
        at + Offset(inset, inset),
        Size(face.width - 2 * inset, face.height - 2 * inset),
        CornerRadius(corner.x / 2),
        style = Stroke(TRIM.toPx()),
    )
    val band = LASHING.toPx()
    val from = LASHING_AT.toPx()
    val overhang = band * OVERHANG
    for (x in listOf(from, size.width - from)) {
        drawLashing(x, at.y - overhang, at.y + face.height + overhang, band, p)
    }
}

private fun lighten(c: Color): Color =
    Color(
        c.red + (1 - c.red) * LIGHTEN,
        c.green + (1 - c.green) * LIGHTEN,
        c.blue + (1 - c.blue) * LIGHTEN,
    )

private val PLANK_PADDING = 30.dp
private val PLANK_CORNER = 4.dp
private val TRIM_INSET = 4.dp
private val TRIM = 1.5.dp
private val LASHING = 9.dp
private val LASHING_AT = 15.dp
private const val OVERHANG = 0.3f
private const val TRIM_ALPHA = 0.35f
private const val LIGHTEN = 0.16f
private const val PRESS_MS = 70
private const val LONG_LABEL = 13
private const val LONG_SCALE = 1.18f
private const val DISABLED_ALPHA = 0.45f
