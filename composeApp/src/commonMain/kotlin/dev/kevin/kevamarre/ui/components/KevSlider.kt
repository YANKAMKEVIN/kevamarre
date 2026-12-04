package dev.kevin.kevamarre.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import dev.kevin.kevamarre.ui.theme.Dimens
import dev.kevin.kevamarre.ui.theme.KevTheme

/**
 * Curseur de volume dessiné dans la direction artistique du jeu : un cordage tendu et une bouée à faire
 * glisser. Toute la hauteur (48 dp) se touche ; le lecteur d'écran peut le régler directement.
 */
@Composable
fun KevSlider(
    value: Float,
    onChange: (Float) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
) {
    val p = KevTheme.colors
    val change by rememberUpdatedState(onChange)
    val current = value.coerceIn(0f, 1f)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(Dimens.minTouch)
            .pointerInput(Unit) {
                val r = BUOY.toPx() / 2
                detectTapGestures { change(fraction(it.x, size.width.toFloat(), r)) }
            }.pointerInput(Unit) {
                val r = BUOY.toPx() / 2
                detectHorizontalDragGestures { event, _ ->
                    event.consume()
                    change(fraction(event.position.x, size.width.toFloat(), r))
                }
            }.semantics {
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo(current, 0f..1f)
                setProgress { target ->
                    change(target.coerceIn(0f, 1f))
                    true
                }
            },
    ) {
        val r = BUOY.toPx() / 2
        val y = size.height / 2
        val left = r
        val right = size.width - r
        val x = left + (right - left) * current
        val rope = ROPE.toPx()
        drawLine(p.paperEdge, Offset(left, y), Offset(right, y), rope, StrokeCap.Round)
        drawLine(p.ink, Offset(left, y), Offset(x, y), rope, StrokeCap.Round)
        drawCircle(p.paper, r, Offset(x, y))
        drawCircle(p.ink, r - RIM.toPx() / 2, Offset(x, y), style = Stroke(RIM.toPx()))
        drawCircle(p.ink, r * CORE, Offset(x, y))
    }
}

/** Valeur (0..1) sous le doigt, la bouée restant entière dans la piste. */
internal fun fraction(
    x: Float,
    width: Float,
    radius: Float,
): Float {
    val span = width - 2 * radius
    return if (span <= 0f) 0f else ((x - radius) / span).coerceIn(0f, 1f)
}

private val BUOY = 28.dp
private val ROPE = 6.dp
private val RIM = 3.dp
private const val CORE = 0.28f
