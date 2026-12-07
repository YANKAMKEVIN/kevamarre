package dev.kevin.kevamarre.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kevin.kevamarre.presentation.home.HomeUiState
import dev.kevin.kevamarre.resources.Res
import dev.kevin.kevamarre.resources.home_chest
import dev.kevin.kevamarre.resources.home_chest_done
import dev.kevin.kevamarre.ui.components.KnotBoard
import dev.kevin.kevamarre.ui.components.drawChest
import dev.kevin.kevamarre.ui.components.drawRope
import dev.kevin.kevamarre.ui.theme.Dimens
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/** Nœuds de la ligne de loch : un par niveau entre deux coffres. */
const val LOG_KNOTS = 10

/** Nœuds déjà filés sur la ligne de loch pour une progression [progress] (0 à 1) vers le prochain coffre. */
fun logKnots(progress: Float): Int = (progress.coerceIn(0f, 1f) * LOG_KNOTS).roundToInt()

/**
 * Le prochain coffre, compté comme on mesurait la vitesse d'un navire : une ligne de loch, une corde à
 * nœuds réguliers. Chaque niveau réussi file un nœud (peint en rouge) ; au dixième, le coffre s'ouvre.
 */
@Composable
fun ChestLogLine(
    state: HomeUiState,
    modifier: Modifier = Modifier,
) {
    val p = KevTheme.colors
    val text =
        if (state.toNextChest > 0) {
            pluralStringResource(Res.plurals.home_chest, state.toNextChest, state.toNextChest)
        } else {
            stringResource(Res.string.home_chest_done)
        }
    val filled = logKnots(state.chestProgress)
    KnotBoard(
        modifier
            .testTag("coffre")
            .semantics(mergeDescendants = true) {},
        screws = false,
    ) {
        Row(
            Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Canvas(Modifier.size(Dimens.chip)) { drawChest(p, open = false) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(text, style = KevTheme.type.label.copy(color = p.onBoard), maxLines = 1)
                Canvas(Modifier.fillMaxWidth().height(LINE_HEIGHT)) {
                    val y = size.height / 2
                    val rope =
                        Path().apply {
                            moveTo(0f, y)
                            lineTo(size.width, y)
                        }
                    drawRope(rope, ROPE.toPx(), p)
                    val r = size.height / 2
                    val step = (size.width - 2 * r) / (LOG_KNOTS - 1)
                    repeat(LOG_KNOTS) { i ->
                        val at = Offset(r + step * i, y)
                        drawCircle(p.ropeDark, r, at)
                        drawCircle(if (i < filled) p.buoy else p.rope, r * KNOT_FACE, at)
                    }
                }
            }
        }
    }
}

private val LINE_HEIGHT = 12.dp
private val ROPE = 4.dp
private const val KNOT_FACE = 0.72f
