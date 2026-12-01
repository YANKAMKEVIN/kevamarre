package dev.kevin.kevamarre.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
    val bob =
        if (LocalFast.current) {
            0f
        } else {
            val t by rememberInfiniteTransition().animateFloat(0f, 1f, infiniteRepeatable(tween(BOB_MS), RepeatMode.Reverse))
            t
        }
    Canvas(modifier.aspectRatio(RATIO)) { drawCrab(pose, p, bob) }
}

/** Dessine Pince dans toute la zone (repère de 100 x 86). */
fun DrawScope.drawCrab(
    pose: CrabPose,
    p: Palette,
    bob: Float = 0f,
) {
    val u = size.width / 100f
    val lift = (if (pose == CrabPose.HAPPY) -5f else -2f) * bob * u
    val shell = p.action
    val dark = p.actionDeep
    val line = Stroke(4.2f * u, cap = StrokeCap.Round)

    fun at(
        x: Float,
        y: Float,
    ) = Offset(x * u, y * u + lift)

    // Pattes
    for (side in listOf(-1f, 1f)) {
        for (i in 0..2) {
            val y = 58f + i * 7f
            drawLine(dark, at(50f + side * 24f, y), at(50f + side * (38f + i * 2f), y + 9f), line.width, StrokeCap.Round)
        }
    }
    // Pinces : levées quand Pince est content, l'une au menton quand il réfléchit.
    for (side in listOf(-1f, 1f)) {
        val up = pose == CrabPose.HAPPY || (pose == CrabPose.THINK && side > 0)
        val cx = 50f + side * if (up) 40f else 42f
        val cy = if (up) 24f else 44f
        drawLine(dark, at(50f + side * 27f, 52f), at(cx, cy + 6f), line.width, StrokeCap.Round)
        val start = if (side > 0) 300f else 0f
        drawArc(
            shell,
            start + if (up) -60f else 0f,
            300f,
            true,
            at(cx - 11f, cy - 11f),
            Size(22f * u, 22f * u),
        )
    }
    // Carapace
    drawOval(dark, at(20f, 38f), Size(60f * u, 42f * u))
    drawOval(shell, at(20f, 35f), Size(60f * u, 41f * u))
    drawOval(Color.White.copy(alpha = 0.18f), at(27f, 39f), Size(30f * u, 12f * u))
    // Yeux
    for (side in listOf(-1f, 1f)) {
        val ex = 50f + side * 12f
        drawLine(dark, at(ex, 38f), at(ex, 27f), line.width, StrokeCap.Round)
        drawCircle(Color.White, 7.5f * u, at(ex, 24f))
        if (pose == CrabPose.HAPPY) {
            drawArc(
                p.ironDark,
                200f,
                140f,
                false,
                at(ex - 4.5f, 21.5f),
                Size(9f * u, 8f * u),
                style = Stroke(2.4f * u, cap = StrokeCap.Round),
            )
        } else {
            val look = if (pose == CrabPose.THINK) Offset(1.5f * u, -2.2f * u) else Offset(0f, 0.8f * u)
            drawCircle(p.ironDark, 3.4f * u, at(ex, 24f) + look)
            drawCircle(Color.White, 1.1f * u, at(ex + 1.2f, 22.6f) + look)
        }
    }
    // Sourire
    val smile = if (pose == CrabPose.HAPPY) 150f else 110f
    drawArc(
        p.ironDark,
        90f - smile / 2,
        smile,
        false,
        at(41f, 49f),
        Size(18f * u, if (pose == CrabPose.THINK) 6f * u else 13f * u),
        style = Stroke(2.6f * u, cap = StrokeCap.Round),
    )
    // Bonnet de marin
    drawArc(Color.White, 180f, 180f, true, at(36f, 3f), Size(28f * u, 26f * u))
    drawRoundRect(
        p.ironDark,
        at(33f, 14f),
        Size(34f * u, 5.5f * u),
        androidx.compose.ui.geometry
            .CornerRadius(2.5f * u),
    )
    drawCircle(dark, 3f * u, at(50f, 3.5f))
}

private const val RATIO = 100f / 86f
private const val BOB_MS = 1300
