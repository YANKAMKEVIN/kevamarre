package dev.kevin.kevamarre.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import dev.kevin.kevamarre.ui.theme.Dimens
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Spacing

/** Bouton rond à icône (pause, annuler, indice…), avec une pastille de compteur facultative. */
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
                    .clip(CircleShape)
                    .background(p.paper)
                    .border(Dimens.border, if (highlighted) p.gold else p.paperEdge, CircleShape)
                    .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                        feedback()
                        onClick()
                    },
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = contentDescription, tint = p.ink, modifier = Modifier.size(Dimens.icon))
        }
        if (badge != null) {
            Text(
                badge,
                style = KevTheme.type.label.copy(color = p.paper),
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .defaultMinSize(minWidth = Spacing.xl)
                        .clip(CircleShape)
                        .background(p.ink)
                        .padding(horizontal = Spacing.s, vertical = Spacing.xxs),
            )
        }
    }
}

private const val PRESSED_SCALE = 0.88f
private const val PRESS_MS = 70
private const val DISABLED_ALPHA = 0.4f
