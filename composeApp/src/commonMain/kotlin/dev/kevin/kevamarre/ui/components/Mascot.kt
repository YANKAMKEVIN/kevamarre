package dev.kevin.kevamarre.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Palette

/** Humeurs de Pince, le crabe mousse qui accompagne le joueur. */
enum class CrabPose { IDLE, HAPPY, THINK }

/** Pince, la mascotte : un petit crabe à bonnet de marin, dessiné au trait (aucune image). */
@Composable
fun Crab(
    pose: CrabPose,
    modifier: Modifier = Modifier,
) {
    val p = KevTheme.colors
    val fast = LocalFast.current
    val bob = remember { Animatable(0f) }
    // Quelques sautillements à l'arrivée (et à chaque changement d'humeur), puis Pince se tient tranquille :
    // l'écran ne se redessine plus pour rien.
    LaunchedEffect(pose, fast) {
        if (fast) return@LaunchedEffect
        repeat(BOBS) {
            bob.animateTo(1f, tween(BOB_MS))
            bob.animateTo(0f, tween(BOB_MS))
        }
    }
    Canvas(modifier.aspectRatio(RATIO)) { drawCrab(pose, p, bob.value) }
}

/** Dessine Pince dans toute la zone (repère de 100 x 86). */
fun DrawScope.drawCrab(
    pose: CrabPose,
    p: Palette,
    bob: Float = 0f,
) {
    val u = size.width / 100f
    val pen = CrabPen(pose, p, u, (if (pose == CrabPose.HAPPY) -5f else -2f) * bob * u)
    crabLimbs(pen)
    // Carapace
    drawOval(p.actionDeep, pen.at(20f, 38f), Size(60f * u, 42f * u))
    drawOval(p.action, pen.at(20f, 35f), Size(60f * u, 41f * u))
    drawOval(Color.White.copy(alpha = 0.18f), pen.at(27f, 39f), Size(30f * u, 12f * u))
    crabFace(pen)
    // Bonnet de marin
    drawArc(Color.White, 180f, 180f, true, pen.at(36f, 3f), Size(28f * u, 26f * u))
    drawRoundRect(p.ironDark, pen.at(33f, 14f), Size(34f * u, 5.5f * u), CornerRadius(2.5f * u))
    drawCircle(p.actionDeep, 3f * u, pen.at(50f, 3.5f))
}

/** Repère de dessin de Pince : unité, soulèvement et couleurs. */
private class CrabPen(
    val pose: CrabPose,
    val p: Palette,
    val u: Float,
    val lift: Float,
) {
    val limb = 4.2f * u

    fun at(
        x: Float,
        y: Float,
    ) = Offset(x * u, y * u + lift)
}

/** Pattes et pinces : levées quand Pince est content, l'une au menton quand il réfléchit. */
private fun DrawScope.crabLimbs(pen: CrabPen) {
    val u = pen.u
    val dark = pen.p.actionDeep
    for (side in listOf(-1f, 1f)) {
        for (i in 0..2) {
            val y = 58f + i * 7f
            drawLine(dark, pen.at(50f + side * 24f, y), pen.at(50f + side * (38f + i * 2f), y + 9f), pen.limb, StrokeCap.Round)
        }
        val up = pen.pose == CrabPose.HAPPY || (pen.pose == CrabPose.THINK && side > 0)
        val cx = 50f + side * if (up) 40f else 42f
        val cy = if (up) 24f else 44f
        drawLine(dark, pen.at(50f + side * 27f, 52f), pen.at(cx, cy + 6f), pen.limb, StrokeCap.Round)
        val start = (if (side > 0) 300f else 0f) + if (up) -60f else 0f
        drawArc(pen.p.action, start, 300f, true, pen.at(cx - 11f, cy - 11f), Size(22f * u, 22f * u))
    }
}

/** Yeux sur tiges et sourire. */
private fun DrawScope.crabFace(pen: CrabPen) {
    val u = pen.u
    val ink = pen.p.ironDark
    val pose = pen.pose
    for (side in listOf(-1f, 1f)) {
        val ex = 50f + side * 12f
        drawLine(pen.p.actionDeep, pen.at(ex, 38f), pen.at(ex, 27f), pen.limb, StrokeCap.Round)
        drawCircle(Color.White, 7.5f * u, pen.at(ex, 24f))
        if (pose == CrabPose.HAPPY) {
            val lid = Stroke(2.4f * u, cap = StrokeCap.Round)
            drawArc(ink, 200f, 140f, false, pen.at(ex - 4.5f, 21.5f), Size(9f * u, 8f * u), style = lid)
        } else {
            val look = if (pose == CrabPose.THINK) Offset(1.5f * u, -2.2f * u) else Offset(0f, 0.8f * u)
            drawCircle(ink, 3.4f * u, pen.at(ex, 24f) + look)
            drawCircle(Color.White, 1.1f * u, pen.at(ex + 1.2f, 22.6f) + look)
        }
    }
    val smile = if (pose == CrabPose.HAPPY) 150f else 110f
    val mouth = Size(18f * u, if (pose == CrabPose.THINK) 6f * u else 13f * u)
    drawArc(ink, 90f - smile / 2, smile, false, pen.at(41f, 49f), mouth, style = Stroke(2.6f * u, cap = StrokeCap.Round))
}

private const val RATIO = 100f / 86f
private const val BOB_MS = 1300
private const val BOBS = 3
