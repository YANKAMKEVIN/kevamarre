package dev.kevin.kevamarre.ui.board

import androidx.compose.ui.geometry.Offset
import dev.kevin.kevamarre.domain.model.BOARD_H
import dev.kevin.kevamarre.domain.model.BOARD_W
import dev.kevin.kevamarre.domain.model.Level
import dev.kevin.kevamarre.domain.model.Point
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Passage des unités de quai (100 x 120) aux pixels de l'écran, quai centré dans la zone disponible. */
internal data class BoardGeometry(
    val width: Float,
    val height: Float,
) {
    /** Pixels par unité de quai. */
    val scale: Float = min(width / BOARD_W.toFloat(), height / BOARD_H.toFloat())
    private val ox = (width - BOARD_W.toFloat() * scale) / 2
    private val oy = (height - BOARD_H.toFloat() * scale) / 2

    fun px(p: Point): Offset = Offset(ox + p.x.toFloat() * scale, oy + p.y.toFloat() * scale)

    fun units(o: Offset): Point = Point(((o.x - ox) / scale).toDouble(), ((o.y - oy) / scale).toDouble())
}

/** Position d'une bitte, entraînée par son cabestan s'il est en train de tourner. */
internal fun bollardAt(
    level: Level,
    bollard: Int,
    capstanAngles: List<Double>,
): Point {
    val p = level.bollards[bollard]
    val c = level.capstanOf(bollard)
    val angle = capstanAngles.getOrNull(c) ?: return p
    if (angle == 0.0) return p
    val o = level.capstans[c].center(level.bollards)
    val dx = p.x - o.x
    val dy = p.y - o.y
    return Point(o.x + dx * cos(angle) - dy * sin(angle), o.y + dx * sin(angle) + dy * cos(angle))
}
