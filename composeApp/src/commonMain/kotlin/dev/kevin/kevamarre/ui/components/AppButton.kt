package dev.kevin.kevamarre.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import dev.kevin.kevamarre.ui.theme.Dimens
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Spacing
import kotlin.math.roundToInt

/** Rangs de bouton : le corail est réservé à l'action principale de l'écran. */
enum class ButtonStyle { MAIN, SOFT, DANGER }

/**
 * Bouton « bonbon » : une face bombée posée sur une semelle plus sombre. Il s'enfonce sous le doigt
 * dès le contact, joue le son d'interface et un effleurement haptique.
 */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.SOFT,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val p = KevTheme.colors
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sink by animateFloatAsState(if (pressed) 1f else 0f, tween(PRESS_MS))
    val (top, bottom, lip) =
        when (style) {
            ButtonStyle.MAIN -> Triple(lighten(p.action), p.action, p.actionDeep)
            ButtonStyle.SOFT -> Triple(p.paper, p.paper, p.paperEdge)
            ButtonStyle.DANGER -> Triple(p.rust, p.rust, p.ironDark)
        }
    val main = style != ButtonStyle.SOFT
    val textStyle = if (style == ButtonStyle.MAIN) KevTheme.type.buttonBig else KevTheme.type.button
    val content = if (main) p.onAction else p.ink
    val lipPx = Dimens.buttonLip
    Row(
        modifier =
            modifier
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .defaultMinSize(minHeight = if (style == ButtonStyle.MAIN) Dimens.mainButtonHeight else Dimens.buttonHeight)
                .drawBehind {
                    val l = lipPx.toPx()
                    val r = CornerRadius(size.height / 2)
                    val face = Size(size.width, size.height - l)
                    drawRoundRect(lip, Offset(0f, l), face, r)
                    val at = Offset(0f, l * sink)
                    drawRoundRect(Brush.verticalGradient(listOf(top, bottom), at.y, at.y + face.height), at, face, r)
                    val shine = Size(face.width - face.height * SHINE_INSET, face.height * SHINE_HEIGHT)
                    drawRoundRect(
                        Color.White.copy(alpha = if (main) SHINE_ALPHA else 0f),
                        Offset((face.width - shine.width) / 2, at.y + face.height * SHINE_TOP),
                        shine,
                        CornerRadius(shine.height / 2),
                    )
                }.clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                    feedback()
                    onClick()
                }.padding(horizontal = Spacing.xl)
                .padding(bottom = lipPx)
                .offset { IntOffset(0, (lipPx.toPx() * sink).roundToInt()) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterHorizontally),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(Dimens.icon))
        Text(text, style = textStyle.copy(color = content), textAlign = TextAlign.Center, maxLines = 1)
    }
}

private fun lighten(c: Color): Color =
    Color(
        c.red + (1 - c.red) * LIGHTEN,
        c.green + (1 - c.green) * LIGHTEN,
        c.blue + (1 - c.blue) * LIGHTEN,
    )

private const val LIGHTEN = 0.22f
private const val PRESS_MS = 70
private const val DISABLED_ALPHA = 0.45f
private const val SHINE_ALPHA = 0.22f
private const val SHINE_INSET = 0.9f
private const val SHINE_HEIGHT = 0.26f
private const val SHINE_TOP = 0.1f
