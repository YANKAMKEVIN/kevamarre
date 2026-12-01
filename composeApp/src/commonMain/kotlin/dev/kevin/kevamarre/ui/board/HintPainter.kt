package dev.kevin.kevamarre.ui.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import dev.kevin.kevamarre.domain.model.Board
import dev.kevin.kevamarre.domain.model.Move
import dev.kevin.kevamarre.ui.theme.Palette

/**
 * Le geste conseillé, montré sur le quai : une main fantôme refait le geste en boucle
 * (tirer un bout jusqu'à sa bitte, ou toucher le moyeu d'un cabestan). [phase] va de 0 à 1.
 */
internal fun DrawScope.paintHint(
    geo: BoardGeometry,
    board: Board,
    hint: Move,
    p: Palette,
    phase: Float,
) {
    val u = geo.scale
    val level = board.level
    when (hint) {
        is Move.Shift -> {
            if (board.isFreed(hint.rope)) return
            val from = geo.px(level.bollards[board.end(hint.rope, hint.end)])
            val to = geo.px(level.bollards[hint.to])
            drawLine(
                p.gold,
                from,
                to,
                PATH_STROKE * u,
                StrokeCap.Round,
                PathEffect.dashPathEffect(floatArrayOf(DASH * u, DASH * u), -phase * DASH * 2 * u * DASH_SPEED),
            )
            drawCircle(p.gold, Sizes.TARGET * u, to, style = Stroke(RING_STROKE * u))
            drawCircle(p.gold.copy(alpha = FILL), Sizes.TARGET * u, to)
            val t = ((phase - TRAVEL_FROM) / (TRAVEL_TO - TRAVEL_FROM)).coerceIn(0f, 1f)
            val eased = t * t * (3 - 2 * t)
            paintHand(from + (to - from) * eased, u, p, pressed = phase < TRAVEL_TO)
        }
        is Move.Turn -> {
            val center = geo.px(level.capstans[hint.capstan].center(level.bollards))
            val pulse = if (phase < 0.5f) phase * 2 else (1 - phase) * 2
            drawCircle(p.gold, (Sizes.HUB + 2f + pulse * 2f) * u, center, style = Stroke(RING_STROKE * u))
            paintHand(center + Offset(0f, pulse * u), u, p, pressed = pulse > 0.5f)
        }
    }
}

/** Main fantôme : l'index posé sur [tip]. */
private fun DrawScope.paintHand(
    tip: Offset,
    u: Float,
    p: Palette,
    pressed: Boolean,
) {
    if (pressed) drawCircle(Color.White.copy(alpha = TOUCH_ALPHA), TOUCH * u, tip)
    rotate(HAND_TILT, tip) {
        val finger = Size(FINGER_W * u, FINGER_H * u)
        val palm = Size(PALM_W * u, PALM_H * u)
        val fingerAt = Offset(tip.x - finger.width / 2, tip.y - 0.4f * u)
        val palmAt = Offset(tip.x - finger.width / 2 - 0.6f * u, tip.y + FINGER_H * 0.55f * u)
        val edge = OUTLINE * u
        val grow = Offset(edge, edge)
        drawRoundRect(
            p.ironDark,
            fingerAt - grow,
            Size(finger.width + 2 * edge, finger.height + 2 * edge),
            CornerRadius(finger.width / 2 + edge),
        )
        drawRoundRect(p.ironDark, palmAt - grow, Size(palm.width + 2 * edge, palm.height + 2 * edge), CornerRadius(PALM_R * u + edge))
        drawRoundRect(Color.White, fingerAt, finger, CornerRadius(finger.width / 2))
        drawRoundRect(Color.White, palmAt, palm, CornerRadius(PALM_R * u))
    }
}

/** Anneau du bout choisi par un toucher simple. */
internal fun DrawScope.paintSelection(
    at: Offset,
    u: Float,
    p: Palette,
    pulse: Float,
) {
    drawCircle(p.gold, (Sizes.LOOP + 2.2f + pulse) * u, at, style = Stroke(RING_STROKE * u))
    drawCircle(p.gold.copy(alpha = FILL), (Sizes.LOOP + 2.2f + pulse) * u, at)
}

private const val PATH_STROKE = 1.1f
private const val DASH = 2.2f
private const val DASH_SPEED = 3f
private const val RING_STROKE = 1f
private const val FILL = 0.22f
private const val TRAVEL_FROM = 0.18f
private const val TRAVEL_TO = 0.78f
private const val TOUCH = 3.6f
private const val TOUCH_ALPHA = 0.45f
private const val HAND_TILT = -20f
private const val FINGER_W = 2.9f
private const val FINGER_H = 7.2f
private const val PALM_W = 6.6f
private const val PALM_H = 5.6f
private const val PALM_R = 2.2f
private const val OUTLINE = 0.45f
