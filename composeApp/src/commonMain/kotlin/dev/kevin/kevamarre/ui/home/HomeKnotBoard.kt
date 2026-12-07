package dev.kevin.kevamarre.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.kevin.kevamarre.presentation.home.HomeEvent
import dev.kevin.kevamarre.presentation.home.HomeUiState
import dev.kevin.kevamarre.resources.Res
import dev.kevin.kevamarre.resources.home_album
import dev.kevin.kevamarre.resources.home_daily
import dev.kevin.kevamarre.resources.home_daily_done
import dev.kevin.kevamarre.resources.home_levels
import dev.kevin.kevamarre.resources.knot_chaise
import dev.kevin.kevamarre.resources.knot_huit
import dev.kevin.kevamarre.resources.knot_plat
import dev.kevin.kevamarre.ui.components.Knot
import dev.kevin.kevamarre.ui.components.KnotBoard
import dev.kevin.kevamarre.ui.components.LocalUiFeedback
import dev.kevin.kevamarre.ui.components.drawKnot
import dev.kevin.kevamarre.ui.theme.Dimens
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Palette
import dev.kevin.kevamarre.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Une entrée du menu sur la planche à nœuds : son nœud, son étiquette, le nom du nœud, son étiquette de test. */
private data class KnotEntry(
    val knot: Knot,
    val label: StringResource,
    val knotName: StringResource,
    val tag: String,
    val event: HomeEvent,
)

/**
 * La planche à nœuds de l'accueil : trois nœuds marins vissés sur le bois, chacun avec son étiquette.
 * Chaque nœud est un bouton (quai du jour, carte des quais, pavillons).
 */
@Composable
fun HomeKnotBoard(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries =
        listOf(
            KnotEntry(
                Knot.CHAISE,
                if (state.isDailyDone) Res.string.home_daily_done else Res.string.home_daily,
                Res.string.knot_chaise,
                "quotidien",
                HomeEvent.DailyClicked,
            ),
            KnotEntry(Knot.HUIT, Res.string.home_levels, Res.string.knot_huit, "niveaux", HomeEvent.LevelsClicked),
            KnotEntry(Knot.PLAT, Res.string.home_album, Res.string.knot_plat, "album", HomeEvent.AlbumClicked),
        )
    KnotBoard(modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth().testTag("planche-a-noeuds")) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.m, vertical = Spacing.s),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            entries.forEach { entry ->
                KnotButton(entry, { onEvent(entry.event) }, Modifier.weight(1f))
            }
        }
    }
}

/** Un nœud de la planche et son étiquette : tout le bloc se touche (bien plus de 48 dp). */
@Composable
private fun KnotButton(
    entry: KnotEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = KevTheme.colors
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f, tween(PRESS_MS))
    Column(
        modifier
            .defaultMinSize(minHeight = Dimens.minTouch)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }.clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                feedback()
                onClick()
            }.testTag(entry.tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Canvas(Modifier.size(KNOT)) { drawKnot(entry.knot, p) }
        Column(
            Modifier
                .fillMaxWidth()
                .drawBehind { drawLabel(p) }
                .padding(horizontal = Spacing.s, vertical = Spacing.xs),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(entry.label),
                style = KevTheme.type.label.copy(color = p.navy),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(entry.knotName),
                style = KevTheme.type.caption.copy(color = p.navy),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** L'étiquette d'un nœud : une plaquette de toile clouée par deux pointes de laiton. */
private fun DrawScope.drawLabel(p: Palette) {
    val corner = CornerRadius(LABEL_CORNER.toPx())
    val edge = LABEL_EDGE.toPx()
    drawRoundRect(p.rope, cornerRadius = corner)
    drawRoundRect(p.ropeDark, Offset(edge / 2, edge / 2), Size(size.width - edge, size.height - edge), corner, style = Stroke(edge))
    val pin = PIN.toPx()
    for (x in listOf(pin * 2, size.width - pin * 2)) {
        drawCircle(p.ropeDark, pin * PIN_RIM, Offset(x, pin * 2))
        drawCircle(p.brass, pin, Offset(x, pin * 2))
    }
}

private val KNOT = 46.dp
private val LABEL_CORNER = 3.dp
private val LABEL_EDGE = 1.dp
private val PIN = 2.dp
private const val PIN_RIM = 1.4f
private const val PRESSED_SCALE = 0.94f
private const val PRESS_MS = 70
