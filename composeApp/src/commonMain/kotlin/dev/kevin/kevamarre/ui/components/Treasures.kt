package dev.kevin.kevamarre.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import dev.kevin.kevamarre.ui.theme.Palette
import dev.kevin.kevamarre.ui.theme.RopeColors

/** Un coffre de bois cerclé d'or, dessiné dans toute la zone ; [open] : couvercle levé, lueur dorée. */
fun DrawScope.drawChest(
    p: Palette,
    open: Boolean,
) {
    val w = size.width
    val h = size.height
    val body = Offset(w * 0.1f, h * 0.45f)
    val bodySize = Size(w * 0.8f, h * 0.47f)
    val r = CornerRadius(w * 0.06f)
    if (open) drawCircle(p.gold.copy(alpha = 0.45f), w * 0.42f, Offset(w / 2, h * 0.42f))
    val lidTop = if (open) h * 0.02f else h * 0.16f
    drawArc(p.woodDark, 180f, 180f, true, Offset(w * 0.1f, lidTop), Size(w * 0.8f, h * 0.6f))
    drawArc(p.wood, 180f, 180f, true, Offset(w * 0.14f, lidTop + h * 0.04f), Size(w * 0.72f, h * 0.52f))
    if (open) drawRect(p.ironDark, Offset(w * 0.13f, h * 0.32f), Size(w * 0.74f, h * 0.15f))
    drawRoundRect(p.woodDark, body, bodySize, r)
    drawRoundRect(p.wood, body + Offset(w * 0.03f, h * 0.03f), Size(bodySize.width - w * 0.06f, bodySize.height - h * 0.06f), r)
    for (x in listOf(0.26f, 0.74f)) {
        drawLine(p.goldDeep, Offset(w * x, body.y), Offset(w * x, body.y + bodySize.height), w * 0.06f)
    }
    drawRoundRect(p.goldDeep, Offset(w * 0.42f, h * 0.5f), Size(w * 0.16f, h * 0.2f), CornerRadius(w * 0.03f))
    drawRoundRect(p.gold, Offset(w * 0.44f, h * 0.52f), Size(w * 0.12f, h * 0.16f), CornerRadius(w * 0.02f))
    drawCircle(p.ironDark, w * 0.022f, Offset(w / 2, h * 0.6f))
}

/** Nombre de pavillons de l'album. */
const val FLAG_COUNT = 8

/**
 * Un pavillon de marine imaginaire (motif propre à son numéro), flottant à sa hampe.
 * [owned] faux : simple silhouette, le motif reste une surprise.
 */
fun DrawScope.drawFlag(
    index: Int,
    p: Palette,
    owned: Boolean,
) {
    val w = size.width
    val h = size.height
    val left = w * 0.2f
    val top = h * 0.12f
    val fw = w * 0.68f
    val fh = h * 0.52f
    drawLine(p.ropeShade, Offset(w * 0.16f, h * 0.06f), Offset(w * 0.16f, h * 0.96f), w * 0.05f, StrokeCap.Round)
    val cloth =
        Path().apply {
            moveTo(left, top)
            quadraticTo(left + fw * 0.5f, top - fh * 0.12f, left + fw, top + fh * 0.06f)
            lineTo(left + fw, top + fh * 1.02f)
            quadraticTo(left + fw * 0.5f, top + fh * 0.88f, left, top + fh)
            close()
        }
    if (!owned) {
        // Silhouette de toile sur la planche : le motif reste une surprise.
        drawPath(cloth, p.rope.copy(alpha = 0.3f))
        return
    }
    val a = RopeColors.of(index)
    val b = if (index % 2 == 0) Color.White else RopeColors.of(index + 3)
    clipPath(cloth) {
        drawRect(a, Offset(left, top - fh * 0.2f), Size(fw, fh * 1.4f))
        paintPattern(index, b, Offset(left, top), Size(fw, fh))
    }
    drawPath(cloth, p.ironDark, style = Stroke(w * 0.022f))
}

private fun DrawScope.paintPattern(
    index: Int,
    c: Color,
    at: Offset,
    s: Size,
) {
    val mid = Offset(at.x + s.width / 2, at.y + s.height / 2)
    when (index % FLAG_COUNT) {
        0 -> drawCircle(c, s.height * 0.3f, mid)
        1 -> drawRect(c, Offset(at.x, at.y + s.height * 0.36f), Size(s.width, s.height * 0.3f))
        2 -> {
            drawRect(c, Offset(at.x + s.width * 0.4f, at.y - s.height), Size(s.width * 0.2f, s.height * 3))
            drawRect(c, Offset(at.x, at.y + s.height * 0.38f), Size(s.width, s.height * 0.24f))
        }
        3 -> for (i in 0..2) drawRect(c, Offset(at.x + s.width * (0.08f + i * 0.34f), at.y - s.height), Size(s.width * 0.16f, s.height * 3))
        4 -> {
            drawRect(c, at - Offset(0f, s.height), Size(s.width / 2, s.height * 1.5f))
            drawRect(c, mid, Size(s.width / 2, s.height))
        }
        5 -> {
            drawLine(c, at, at + Offset(s.width, s.height), s.height * 0.22f)
            drawLine(c, at + Offset(0f, s.height), at + Offset(s.width, 0f), s.height * 0.22f)
        }
        6 -> {
            val tri =
                Path().apply {
                    moveTo(at.x, at.y - s.height * 0.2f)
                    lineTo(at.x + s.width * 0.62f, mid.y)
                    lineTo(at.x, at.y + s.height * 1.2f)
                    close()
                }
            drawPath(tri, c)
        }
        else -> {
            drawRect(c, at - Offset(0f, s.height * 0.2f), Size(s.width, s.height * 1.4f), style = Stroke(s.height * 0.36f))
            drawCircle(c, s.height * 0.13f, mid)
        }
    }
}
